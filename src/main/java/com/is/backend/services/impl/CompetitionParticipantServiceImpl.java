package com.is.backend.services.impl;

import com.is.backend.domains.dto.competition.CompetitionLobbyDTO;
import com.is.backend.domains.dto.game.LeaderboardEntryDTO;
import com.is.backend.domains.dto.game.ParticipantQuestionDTO;
import com.is.backend.domains.dto.game.ParticipantVariantDTO;
import com.is.backend.domains.dto.game.PowerUpDTO;
import com.is.backend.domains.dto.game.SubmitAnswerRequest;
import com.is.backend.domains.dto.game.TeamLeaderboardEntryDTO;
import com.is.backend.domains.dto.statistics.CompetitionStatisticsDTO;
import com.is.backend.domains.dto.statistics.QuestionStatisticsDTO;
import com.is.backend.domains.dto.statistics.VariantStatisticsDTO;
import com.is.backend.domains.dto.task.GradeRequest;
import com.is.backend.domains.dto.task.SubmissionDTO;
import com.is.backend.domains.dto.task.SubmissionFile;
import com.is.backend.domains.dto.team.LobbyTeamDTO;
import com.is.backend.domains.dto.user.UserDTO;
import com.is.backend.domains.entities.*;
import com.is.backend.repositories.*;
import com.is.backend.services.CompetitionParticipantService;
import com.is.backend.services.components.FileStorage;
import org.springframework.core.io.Resource;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.multipart.MultipartFile;
import org.springframework.web.server.ResponseStatusException;

import java.time.Duration;
import java.time.Instant;
import java.util.*;

@Service
public class CompetitionParticipantServiceImpl implements CompetitionParticipantService {

    private final CompetitionParticipantRepository participants;
    private final CompetitionRepository competitions;
    private final AnswerRepository answers;
    private final TeamRepository teams;
    private final SubmissionRepository submissions;
    private final PowerUpRepository powerUps;
    private final FileStorage fileStorage;
    private static final Integer DURATION = 15;
    private static final Integer EXTRA_SECONDS = 5;
    private static final Random random = new Random();

    public CompetitionParticipantServiceImpl(CompetitionParticipantRepository participants,
                                             CompetitionRepository competitions, AnswerRepository answers,
                                             TeamRepository teams,
                                             SubmissionRepository submissions,
                                             PowerUpRepository powerUps,
                                             FileStorage fileStorage) {
        this.participants = participants;
        this.competitions = competitions;
        this.answers = answers;
        this.teams = teams;
        this.submissions = submissions;
        this.powerUps = powerUps;
        this.fileStorage = fileStorage;
    }

    @Override
    @Transactional
    public CompetitionEntity joinCompetition(UserEntity user, String gameCode) {
        CompetitionEntity competition = competitions.findForUpdateByCode(gameCode.toUpperCase(Locale.ROOT))
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Competition not found"));

        if (competition.getStatus() != CompetitionStatus.WAITING) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, "Competition is no longer waiting");
        }

        Long competitionId = competition.getId();
        if (hasLobbyAccess(competition, user)) {
            return competition;
        }

        if (participants.countByCompetitionId(competitionId) >= competition.getCapacity()) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, "Competition is full");
        }

        participants.save(CompetitionParticipantEntity.builder()
                .competition(competition)
                .user(user)
                .build());
        return competition;
    }

    @Override
    @Transactional(readOnly = true)
    public List<CompetitionEntity> getJoinedCompetitions(UserEntity user) {
        return participants.findTop10ByUserIdOrderByJoinedAtDescIdDesc(user.getId()).stream()
                .map(CompetitionParticipantEntity::getCompetition)
                .toList();
    }

    @Override
    @Transactional(readOnly = true)
    public CompetitionLobbyDTO getLobby(Long competitionId, UserEntity user) {
        CompetitionEntity competition = competitions.findById(competitionId)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Competition not found"));

        if (!hasLobbyAccess(competition, user)) {
            throw new ResponseStatusException(HttpStatus.FORBIDDEN, "Only the host and participants can view the lobby");
        }

        var allParticipants = participants.findAllByCompetitionIdOrderByJoinedAtAscIdAsc(competitionId);

        var players = allParticipants.stream()
                .map(CompetitionParticipantEntity::getUser)
                .map(player -> new UserDTO(player.getId(), player.getName()))
                .toList();

        var lobbyTeams = teams.findAllByCompetitionIdOrderByIdAsc(competitionId).stream()
                .map(team -> toLobbyTeam(team, allParticipants, user))
                .toList();

        return CompetitionLobbyDTO.builder()
                .id(competitionId)
                .quizName(competition.resolveName())
                .code(competition.getCode())
                .capacity(competition.getCapacity())
                .status(competition.getStatus())
                // Competitions created before team mode existed have no mode saved.
                .mode(competition.getCompetitionMode() == null
                        ? CompetitionMode.INDIVIDUAL
                        : competition.getCompetitionMode())
                .maxTeamSize(competition.getMaxTeamSize())
                .type(competition.getType() == null
                        ? CompetitionType.QUIZ
                        : competition.getType())
                .participants(players)
                .teams(lobbyTeams)
                .powerUps(Boolean.TRUE.equals(competition.getPowerUps()))
                .build();
    }

    @Override
    @Transactional(readOnly = true)
    public ParticipantQuestionDTO getCurrentQuestion(Long competitionId, UserEntity user) {
        CompetitionEntity competition = competitions.findById(competitionId)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Competition not found"));

        if(!hasLobbyAccess(competition, user)){
            throw new ResponseStatusException(HttpStatus.FORBIDDEN, "Access denied, user is not a participant in the competition");
        }

        if(competition.getStatus() != CompetitionStatus.IN_PROGRESS){
            throw new ResponseStatusException(HttpStatus.CONFLICT, "Competition is not in progress!");
        }

        if(competition.getType() == CompetitionType.FILE_TASK){
            throw new ResponseStatusException(HttpStatus.CONFLICT, "Competition is not a quiz");
        }

        var questions = competition.getQuiz().getQuestions();
        var currentQuestion = questions.get(competition.getCurrentQuestion());

        List<PowerUpDTO> cards = List.of();
        PowerUpEntity activePowerUp = null;

        var participant = participants.findByCompetitionIdAndUserId(competitionId, user.getId())
                .orElse(null);

        if(participant != null){
            cards = powerUps.findAllByParticipantIdOrderByIdAsc(participant.getId()).stream()
                    .map(this::toPowerUpDTO)
                    .toList();

            activePowerUp = powerUps.findByParticipantIdAndUsedQuestionId(participant.getId(), currentQuestion.getId())
                    .orElse(null);
        }

        int secondsRemaining = getSecondsRemaining(competition, activePowerUp);

        var variants = currentQuestion.getVariants().stream()
                .map(variant -> new ParticipantVariantDTO(variant.getId(), variant.getText()))
                .toList();

        return ParticipantQuestionDTO.builder()
                .id(currentQuestion.getId())
                .text(currentQuestion.getText())
                .variants(variants)
                .questionNum(competition.getCurrentQuestion() + 1)
                .total(questions.size())
                .secondsRemaining(secondsRemaining)
                .powerUps(cards)
                .activePowerUp(activePowerUp == null ? null : activePowerUp.getType())
                .hiddenVariantId(activePowerUp == null ? null : activePowerUp.getHiddenVariantId())
                .build();
    }

    @Override
    @Transactional
    public void submitAnswer(Long competitionId, UserEntity user, SubmitAnswerRequest request) {
        CompetitionEntity competition = competitions.findForUpdateById(competitionId)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Competition not found"));

        var participant = participants.findByCompetitionIdAndUserId(competitionId, user.getId())
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.FORBIDDEN, "Only participants can answer"));

        if(competition.getStatus() != CompetitionStatus.IN_PROGRESS){
            throw new ResponseStatusException(HttpStatus.CONFLICT, "Competition is not in progress!");
        }

        if(competition.getType() == CompetitionType.FILE_TASK){
            throw new ResponseStatusException(HttpStatus.CONFLICT, "Competition is not a quiz");
        }

        var questions = competition.getQuiz().getQuestions();
        var currentQuestion = questions.get(competition.getCurrentQuestion());

        if(!currentQuestion.getId().equals(request.getQuestionId())){
            throw new ResponseStatusException(HttpStatus.CONFLICT, "Not current question!");
        }

        var activePowerUp = powerUps.findByParticipantIdAndUsedQuestionId(participant.getId(), currentQuestion.getId())
                .orElse(null);

        int secondsRemaining = getSecondsRemaining(competition, activePowerUp);

        if(secondsRemaining <= 0){
            throw new ResponseStatusException(HttpStatus.CONFLICT, "No more time left to answer question!");
        }

        if(answers.existsByParticipantIdAndQuestionId(participant.getId(), request.getQuestionId())){
            throw new ResponseStatusException(HttpStatus.CONFLICT, "Participant already answered!");
        }

        var variant = currentQuestion.getVariants().stream()
                .filter(v -> v.getId().equals(request.getVariantId()))
                .findFirst()
                .orElseThrow(() ->
                        new ResponseStatusException(HttpStatus.BAD_REQUEST, "Variant does not belong to this question"));

        boolean correct = variant.getCorrect();
        int points = correct ? secondsRemaining : 0;

        if(activePowerUp != null && activePowerUp.getType() == PowerUpType.DOUBLE_POINTS){
            points *= 2;
        }

        var answerEntity = AnswerEntity.builder()
                .participant(participant)
                .questionId(request.getQuestionId())
                .variantId(request.getVariantId())
                .correct(correct)
                .points(points)
                .answeredAt(Instant.now())
                .build();

        answers.save(answerEntity);
    }

    @Override
    @Transactional(readOnly = true)
    public List<LeaderboardEntryDTO> getLeaderboard(Long competitionId, UserEntity user) {
        CompetitionEntity competition = getFinishedCompetition(competitionId, user);
        boolean fileTask = competition.getType() == CompetitionType.FILE_TASK;

        var players = participants.findAllByCompetitionIdOrderByJoinedAtAscIdAsc(competitionId);

        var allAnswers = answers.findAllByParticipantCompetitionId(competitionId);

        List<LeaderboardEntryDTO> leaderboard = new ArrayList<>();

        for(var p : players){
            var playerAnswers = allAnswers.stream()
                    .filter(a -> Objects.equals(a.getParticipant().getId(), p.getId()))
                    .toList();

            int totalPoints = fileTask
                    ? pointsOf(findSubmission(competition, p))
                    : playerAnswers.stream().mapToInt(AnswerEntity::getPoints).sum();

            long totalCorrect = playerAnswers.stream()
                    .filter(AnswerEntity::isCorrect)
                    .count();

            var entry = LeaderboardEntryDTO.builder()
                    .userId(p.getUser().getId())
                    .participantName(p.getUser().getName())
                    .totalPoints(totalPoints)
                    .correctAnswers((int)totalCorrect)
                    .build();

            leaderboard.add(entry);
        }

        leaderboard.sort(Comparator.comparing(LeaderboardEntryDTO::getTotalPoints).reversed());

        return leaderboard;
    }

    @Override
    @Transactional(readOnly = true)
    public List<TeamLeaderboardEntryDTO> getTeamLeaderboard(Long competitionId, UserEntity user) {
        CompetitionEntity competition = getFinishedCompetition(competitionId, user);

        if (competition.getCompetitionMode() != CompetitionMode.TEAM) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, "Competition is not in team mode");
        }

        boolean fileTask = competition.getType() == CompetitionType.FILE_TASK;

        var allAnswers = answers.findAllByParticipantCompetitionId(competitionId);

        List<TeamLeaderboardEntryDTO> leaderboard = new ArrayList<>();

        for (var team : teams.findAllByCompetitionIdOrderByIdAsc(competitionId)) {
            var teamAnswers = allAnswers.stream()
                    .filter(a -> isMember(a.getParticipant(), team))
                    .toList();

            int totalPoints = fileTask
                    ? pointsOf(submissions.findByTeamId(team.getId()).orElse(null))
                    : teamAnswers.stream().mapToInt(AnswerEntity::getPoints).sum();

            long totalCorrect = teamAnswers.stream()
                    .filter(AnswerEntity::isCorrect)
                    .count();

            leaderboard.add(TeamLeaderboardEntryDTO.builder()
                    .teamId(team.getId())
                    .teamName(team.getName())
                    .totalPoints(totalPoints)
                    .correctAnswers((int) totalCorrect)
                    .build());
        }

        leaderboard.sort(Comparator.comparing(TeamLeaderboardEntryDTO::getTotalPoints).reversed());

        return leaderboard;
    }

    @Override
    @Transactional(readOnly = true)
    public CompetitionStatisticsDTO getCompetitionStatistics(Long competitionId, UserEntity user) {
        CompetitionEntity competition = competitions.findById(competitionId)
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.NOT_FOUND, "Competition not found"));

        if(!competition.getHost().getId().equals(user.getId())){
            throw new ResponseStatusException(
                    HttpStatus.FORBIDDEN, "Access denied, only host can generate statistics!");
        }

        if(competition.getStatus() != CompetitionStatus.FINISHED){
            throw new ResponseStatusException(
                    HttpStatus.CONFLICT, "Competition is not finished");
        }

        if(competition.getType() == CompetitionType.FILE_TASK){
            throw new ResponseStatusException(HttpStatus.CONFLICT, "Competition is not a quiz");
        }

        int participantsNum = participants.countByCompetitionId(competitionId);
        var allAnswersComp = answers.findAllByParticipantCompetitionId(competitionId);
        int totalPoints = allAnswersComp.stream()
                .mapToInt(AnswerEntity::getPoints)
                .sum();

        List<QuestionStatisticsDTO> questionStatistics = new ArrayList<>();

        for(var q : competition.getQuiz().getQuestions()){
            List<VariantStatisticsDTO> variantStatistics = new ArrayList<>();

            var questionAnswers = allAnswersComp.stream()
                    .filter(a -> a.getQuestionId().equals(q.getId()))
                    .toList();

            int answerCount = questionAnswers.size();
            int correctCount = (int)questionAnswers.stream()
                    .filter(AnswerEntity::isCorrect)
                    .count();

            for(var v : q.getVariants()){
                int chosenCount = (int) questionAnswers.stream()
                                .filter(a -> Objects.equals(a.getVariantId(), v.getId()))
                                .count();

                variantStatistics.add(VariantStatisticsDTO.builder()
                        .id(v.getId())
                        .text(v.getText())
                        .correct(v.getCorrect())
                        .chosenCount(chosenCount)
                        .build());
            }

            questionStatistics.add(QuestionStatisticsDTO.builder()
                    .id(q.getId())
                    .text(q.getText())
                    .answeredCount(answerCount)
                    .correctCount(correctCount)
                    .correctPct(100 * correctCount / participantsNum)
                    .variants(variantStatistics)
                    .build()
            );
        }

        return CompetitionStatisticsDTO.builder()
                .participantNumber(participantsNum)
                .meanPoints((double)totalPoints / participantsNum)
                .questionStatistics(questionStatistics)
                .build();
    }

    @Override
    @Transactional
    public SubmissionDTO sendSubmission(MultipartFile file, Long competitionId, UserEntity user) {
        CompetitionEntity competition = competitions.findForUpdateById(competitionId)
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.NOT_FOUND, "Competition not found"));

        var participant = participants.findByCompetitionIdAndUserId(competitionId, user.getId())
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.FORBIDDEN, "Only participants can submit"));

        if(competition.getType() != CompetitionType.FILE_TASK){
            throw new ResponseStatusException(HttpStatus.CONFLICT, "Competition is not a file task");
        }

        if(competition.getStatus() != CompetitionStatus.IN_PROGRESS){
            throw new ResponseStatusException(HttpStatus.CONFLICT, "Competition is not in progress!");
        }

        if(!Instant.now().isBefore(competition.getTask().getDeadline())){
            throw new ResponseStatusException(
                    HttpStatus.CONFLICT, "Can't submit. The deadline has already passed");
        }

        if(file.isEmpty()){
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Empty file");
        }

        SubmissionEntity submission = findSubmission(competition, participant);

        if(submission == null){
            submission = SubmissionEntity.builder()
                    .competition(competition)
                    .sender(participant)
                    .team(participant.getTeam())
                    .build();
        }

        String oldName = submission.getStoredName();

        var name = fileStorage.save(file);

        submission.setSender(participant);
        submission.setOriginalName(file.getOriginalFilename());
        submission.setStoredName(name);
        submission.setSize(file.getSize());
        submission.setSubmittedAt(Instant.now());

        submissions.save(submission);

        if(oldName != null){
            fileStorage.delete(oldName);
        }

        return toSubmissionDTO(submission);
    }

    @Override
    @Transactional(readOnly = true)
    public List<SubmissionDTO> getSubmissions(Long competitionId, UserEntity user){
        CompetitionEntity competition = competitions.findById(competitionId)
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.NOT_FOUND, "Competition not found"));

        if(!competition.getHost().getId().equals(user.getId())){
            throw new ResponseStatusException(HttpStatus.FORBIDDEN, "Only the host can view all submissions");
        }

        if(competition.getType() != CompetitionType.FILE_TASK){
            throw new ResponseStatusException(HttpStatus.CONFLICT, "Competition is not a file task");
        }

        return submissions.findAllByCompetitionIdOrderByIdAsc(competitionId).stream()
                .map(this::toSubmissionDTO)
                .toList();
    }

    @Override
    @Transactional(readOnly = true)
    public SubmissionDTO getMySubmission(Long competitionId, UserEntity user){
        CompetitionEntity competition = competitions.findById(competitionId)
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.NOT_FOUND, "Competition not found"));

        var participant = participants.findByCompetitionIdAndUserId(competitionId, user.getId())
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.FORBIDDEN, "Only participants have a submission"));

        if(competition.getType() != CompetitionType.FILE_TASK){
            throw new ResponseStatusException(HttpStatus.CONFLICT, "Competition is not a file task");
        }

        SubmissionEntity submission = findSubmission(competition, participant);

        if(submission == null){
            return null;
        }

        SubmissionDTO dto = toSubmissionDTO(submission);

        if(competition.getStatus() != CompetitionStatus.FINISHED){
            dto.setPoints(null);
            dto.setFeedback(null);
        }

        return dto;
    }

    @Override
    @Transactional(readOnly = true)
    public SubmissionFile getSubmissionFile(Long submissionId, UserEntity user) {
        SubmissionEntity submission = submissions.findById(submissionId)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Submission not found"));

        if(!canDownload(submission, user)){
            throw new ResponseStatusException(HttpStatus.FORBIDDEN, "Access denied to this submission");
        }

        Resource resource = fileStorage.load(submission.getStoredName());

        if(!resource.exists()){
            throw new ResponseStatusException(HttpStatus.NOT_FOUND, "File not found");
        }

        return new SubmissionFile(resource, submission.getOriginalName());
    }

    @Override
    @Transactional
    public SubmissionDTO gradeSubmission(GradeRequest request, Long submissionId, UserEntity user) {
        SubmissionEntity submission = submissions.findById(submissionId)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Submission not found"));

        CompetitionEntity competition = competitions.findForUpdateById(submission.getCompetition().getId())
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.NOT_FOUND, "Competition not found"));

        if(!competition.getHost().getId().equals(user.getId())){
            throw new ResponseStatusException(HttpStatus.FORBIDDEN, "Only the host can grade submissions");
        }

        if(competition.getStatus() != CompetitionStatus.IN_PROGRESS){
            throw new ResponseStatusException(HttpStatus.CONFLICT, "Competition is not in progress!");
        }

        if(Instant.now().isBefore(competition.getTask().getDeadline())){
            throw new ResponseStatusException(
                    HttpStatus.CONFLICT, "Can't grade before the deadline");
        }

        submission.setPoints(request.getPoints());
        submission.setFeedback(request.getFeedback());

        return toSubmissionDTO(submission);
    }

    @Override
    @Transactional
    public ParticipantQuestionDTO usePowerUp(Long competitionId, Long powerUpId, UserEntity user) {
        CompetitionEntity competition = competitions.findForUpdateById(competitionId)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Competition not found"));

        var participant = participants.findByCompetitionIdAndUserId(competitionId, user.getId())
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.FORBIDDEN, "Only participants can use power ups"));

        if(competition.getStatus() != CompetitionStatus.IN_PROGRESS){
            throw new ResponseStatusException(HttpStatus.CONFLICT, "Competition is not in progress!");
        }

        if(competition.getType() == CompetitionType.FILE_TASK){
            throw new ResponseStatusException(HttpStatus.CONFLICT, "Competition is not a quiz");
        }

        var questions = competition.getQuiz().getQuestions();
        var currentQuestion = questions.get(competition.getCurrentQuestion());

        var powerUp = powerUps.findById(powerUpId)
                .orElseThrow(() ->
                        new ResponseStatusException(HttpStatus.NOT_FOUND, "Power up not found"));

        if(!Objects.equals(participant.getId(), powerUp.getParticipant().getId())){
            throw new ResponseStatusException(HttpStatus.NOT_FOUND, "Wrong participant");
        }

        if(powerUp.getUsedQuestionId() != null){
            throw new ResponseStatusException(HttpStatus.CONFLICT, "Power up was already used");
        }

        if(powerUps.findByParticipantIdAndUsedQuestionId(participant.getId(), currentQuestion.getId()).isPresent()){
            throw new ResponseStatusException(HttpStatus.CONFLICT, "Only one power up can be used per question");
        }

        if(answers.existsByParticipantIdAndQuestionId(participant.getId(), currentQuestion.getId())){
            throw new ResponseStatusException(HttpStatus.CONFLICT, "Participant already answered!");
        }

        if(getSecondsRemaining(competition, null) <= 0){
            throw new ResponseStatusException(HttpStatus.CONFLICT, "No more time left to use a power up!");
        }

        if(powerUp.getType() == PowerUpType.REMOVE_WRONG){
            if(currentQuestion.getVariants().size() < 3){
                throw new ResponseStatusException(HttpStatus.CONFLICT, "Question has too few variants to remove one");
            }

            var wrongVariants = currentQuestion.getVariants().stream()
                    .filter(v -> !v.getCorrect())
                    .toList();

            var hidden = wrongVariants.get(random.nextInt(wrongVariants.size()));

            powerUp.setHiddenVariantId(hidden.getId());
        }

        powerUp.setUsedQuestionId(currentQuestion.getId());

        return getCurrentQuestion(competitionId, user);
    }

    private boolean canDownload(SubmissionEntity submission, UserEntity user) {
        CompetitionEntity competition = submission.getCompetition();

        if(competition.getHost().getId().equals(user.getId())){
            return true;
        }

        var participant = participants.findByCompetitionIdAndUserId(competition.getId(), user.getId())
                .orElse(null);

        if(participant == null){
            return false;
        }

        if(submission.getTeam() != null){
            return isMember(participant, submission.getTeam());
        }

        return submission.getSender().getId().equals(participant.getId());
    }

    private SubmissionEntity findSubmission(CompetitionEntity competition, CompetitionParticipantEntity participant){
        if(competition.getCompetitionMode() == CompetitionMode.TEAM){
            // Before the start a participant may still have no team
            return participant.getTeam() == null
                    ? null
                    : submissions.findByTeamId(participant.getTeam().getId()).orElse(null);
        }

        return submissions.findBySenderId(participant.getId()).orElse(null);
    }

    private int pointsOf(SubmissionEntity submission) {
        return submission == null ? 0 : submission.getPoints();
    }

    private SubmissionDTO toSubmissionDTO(SubmissionEntity submission) {
        UserEntity sender = submission.getSender().getUser();

        return SubmissionDTO.builder()
                .id(submission.getId())
                .sender(new UserDTO(sender.getId(), sender.getName()))
                .teamName(submission.getTeam() == null ? null : submission.getTeam().getName())
                .originalName(submission.getOriginalName())
                .size(submission.getSize())
                .submittedAt(submission.getSubmittedAt())
                .points(submission.getPoints())
                .feedback(submission.getFeedback())
                .build();
    }

    // The checks shared by both leaderboards.
    private CompetitionEntity getFinishedCompetition(Long competitionId, UserEntity user) {
        CompetitionEntity competition = competitions.findById(competitionId)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Competition not found"));

        if(!hasLobbyAccess(competition, user)){
            throw new ResponseStatusException(HttpStatus.FORBIDDEN, "Access denied, user is not a participant in the competition");
        }

        if(competition.getStatus() != CompetitionStatus.FINISHED){
            throw new ResponseStatusException(HttpStatus.CONFLICT, "Competition is not finished!");
        }

        return competition;
    }

    private LobbyTeamDTO toLobbyTeam(TeamEntity team, List<CompetitionParticipantEntity> allParticipants, UserEntity user) {
        var members = allParticipants.stream()
                .filter(p -> isMember(p, team))
                .map(p -> new UserDTO(p.getUser().getId(), p.getUser().getName()))
                .toList();

        boolean userIsMember = members.stream()
                .anyMatch(member -> member.getId().equals(user.getId()));

        return LobbyTeamDTO.builder()
                .id(team.getId())
                .name(team.getName())
                .code(userIsMember ? team.getCode() : null)
                .members(members)
                .build();
    }

    private boolean isMember(CompetitionParticipantEntity participant, TeamEntity team) {
        return participant.getTeam() != null
                && participant.getTeam().getId().equals(team.getId());
    }

    private PowerUpDTO toPowerUpDTO(PowerUpEntity powerUp) {
        return PowerUpDTO.builder()
                .id(powerUp.getId())
                .type(powerUp.getType())
                .used(powerUp.getUsedQuestionId() != null)
                .build();
    }

    // activePowerUp is the card used on the current question, or null if there is none
    private int getSecondsRemaining(CompetitionEntity competition, PowerUpEntity activePowerUp) {
        int duration = DURATION;

        if (activePowerUp != null && activePowerUp.getType() == PowerUpType.EXTRA_TIME) {
            duration += EXTRA_SECONDS;
        }

        long elapsedSeconds = Duration.between(competition.getQuestionStartMoment(), Instant.now()).toSeconds();

        return (int) Math.max(0, duration - elapsedSeconds);
    }

    private boolean hasLobbyAccess(CompetitionEntity competition, UserEntity user) {
        return competition.getHost().getId().equals(user.getId())
                || participants.existsByCompetitionIdAndUserId(competition.getId(), user.getId());
    }
}
