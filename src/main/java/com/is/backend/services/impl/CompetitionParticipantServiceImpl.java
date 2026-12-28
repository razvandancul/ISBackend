package com.is.backend.services.impl;

import com.is.backend.domains.dto.*;
import com.is.backend.domains.entities.*;
import com.is.backend.repositories.AnswerRepository;
import com.is.backend.repositories.CompetitionParticipantRepository;
import com.is.backend.repositories.CompetitionRepository;
import com.is.backend.services.CompetitionParticipantService;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import java.time.Duration;
import java.time.Instant;
import java.util.*;

@Service
public class CompetitionParticipantServiceImpl implements CompetitionParticipantService {

    private final CompetitionParticipantRepository participants;
    private final CompetitionRepository competitions;
    private final AnswerRepository answers;
    private static final Integer DURATION = 15;

    public CompetitionParticipantServiceImpl(CompetitionParticipantRepository participants,
                                             CompetitionRepository competitions, AnswerRepository answers) {
        this.participants = participants;
        this.competitions = competitions;
        this.answers = answers;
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
    public CompetitionLobbyDTO getLobby(Long competitionId, UserEntity user) {
        CompetitionEntity competition = competitions.findById(competitionId)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Competition not found"));

        if (!hasLobbyAccess(competition, user)) {
            throw new ResponseStatusException(HttpStatus.FORBIDDEN, "Only the host and participants can view the lobby");
        }

        var players = participants.findAllByCompetitionIdOrderByJoinedAtAscIdAsc(competitionId).stream()
                .map(CompetitionParticipantEntity::getUser)
                .map(player -> new UserDTO(player.getId(), player.getName()))
                .toList();

        return CompetitionLobbyDTO.builder()
                .id(competitionId)
                .quizName(competition.getQuiz().getName())
                .code(competition.getCode())
                .capacity(competition.getCapacity())
                .status(competition.getStatus())
                .participants(players)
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

        var questions = competition.getQuiz().getQuestions();
        var currentQuestion = questions.get(competition.getCurrentQuestion());

        long elapsedSeconds = Duration.between(competition.getQuestionStartMoment(), Instant.now()).toSeconds();
        int secondsRemaining = (int) Math.max(0, DURATION - elapsedSeconds);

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


        var questions = competition.getQuiz().getQuestions();
        var currentQuestion = questions.get(competition.getCurrentQuestion());

        if(!currentQuestion.getId().equals(request.getQuestionId())){
            throw new ResponseStatusException(HttpStatus.CONFLICT, "Not current question!");
        }

        long elapsedSeconds = Duration.between(competition.getQuestionStartMoment(), Instant.now()).toSeconds();
        int secondsRemaining = (int) Math.max(0, DURATION - elapsedSeconds);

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

        var answerEntity = AnswerEntity.builder()
                .participant(participant)
                .questionId(request.getQuestionId())
                .variantId(request.getVariantId())
                .correct(correct)
                .points(correct ? secondsRemaining : 0)
                .answeredAt(Instant.now())
                .build();

        answers.save(answerEntity);
    }

    @Override
    @Transactional(readOnly = true)
    public List<LeaderboardEntryDTO> getLeaderboard(Long competitionId, UserEntity user) {
        CompetitionEntity competition = competitions.findById(competitionId)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Competition not found"));

        if(!hasLobbyAccess(competition, user)){
            throw new ResponseStatusException(HttpStatus.FORBIDDEN, "Access denied, user is not a participant in the competition");
        }

        if(competition.getStatus() != CompetitionStatus.FINISHED){
            throw new ResponseStatusException(HttpStatus.CONFLICT, "Competition is not finished!");
        }

        var players = participants.findAllByCompetitionIdOrderByJoinedAtAscIdAsc(competitionId);

        var allAnswers = answers.findAllByParticipantCompetitionId(competitionId);

        List<LeaderboardEntryDTO> leaderboard = new ArrayList<>();

        for(var p : players){
            var playerAnswers = allAnswers.stream()
                    .filter(a -> Objects.equals(a.getParticipant().getId(), p.getId()))
                    .toList();

            int totalPoints = playerAnswers.stream()
                    .mapToInt(AnswerEntity::getPoints)
                    .sum();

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


    private boolean hasLobbyAccess(CompetitionEntity competition, UserEntity user) {
        return competition.getHost().getId().equals(user.getId())
                || participants.existsByCompetitionIdAndUserId(competition.getId(), user.getId());
    }
}
