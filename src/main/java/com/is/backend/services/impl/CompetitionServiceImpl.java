package com.is.backend.services.impl;

import com.is.backend.domains.dto.competition.CreateCompetitionRequest;
import com.is.backend.domains.dto.competition.UpdateCompetitionRequest;
import com.is.backend.domains.entities.*;
import com.is.backend.repositories.AnswerRepository;
import com.is.backend.repositories.CompetitionParticipantRepository;
import com.is.backend.repositories.CompetitionRepository;
import com.is.backend.repositories.SubmissionRepository;
import com.is.backend.repositories.TeamRepository;
import com.is.backend.services.components.CodeGenerator;
import com.is.backend.services.components.FileStorage;
import com.is.backend.services.CompetitionService;
import com.is.backend.services.QuizService;
import jakarta.transaction.Transactional;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.web.server.ResponseStatusException;

import java.time.Instant;
import java.time.LocalDate;
import java.util.List;

@Service
public class CompetitionServiceImpl implements CompetitionService {

    private final CompetitionRepository competitionRepository;
    private final QuizService quizService;
    private final CompetitionParticipantRepository participantRepository;
    private final AnswerRepository answerRepository;
    private final TeamRepository teamRepository;
    private final SubmissionRepository submissionRepository;
    private final CodeGenerator codeGenerator;
    private final FileStorage fileStorage;

    public CompetitionServiceImpl(CompetitionRepository competitionRepository, QuizService quizService, CompetitionParticipantRepository participantRepository, AnswerRepository answerRepository, TeamRepository teamRepository, SubmissionRepository submissionRepository, CodeGenerator codeGenerator, FileStorage fileStorage) {
        this.competitionRepository = competitionRepository;
        this.quizService = quizService;
        this.participantRepository = participantRepository;
        this.answerRepository = answerRepository;
        this.teamRepository = teamRepository;
        this.submissionRepository = submissionRepository;
        this.codeGenerator = codeGenerator;
        this.fileStorage = fileStorage;
    }

    @Override
    @Transactional
    public CompetitionEntity createCompetition(CreateCompetitionRequest request, UserEntity host) {
         boolean teamMode = request.getMode() == CompetitionMode.TEAM;

         if (teamMode && (request.getMaxTeamSize() == null || request.getMaxTeamSize() < 2)) {
             throw new ResponseStatusException(
                     HttpStatus.BAD_REQUEST, "Team size must be at least 2");
         }

         var quizEntity = quizService.findByIdAndAuthorId(request.getQuizId(), host.getId());

         var copy = quizService.copyQuiz(quizEntity);

         CompetitionEntity competitionEntity = CompetitionEntity.builder()
                 .code(generateUniqueCode())
                 .createdAt(LocalDate.now())
                 .host(host)
                 .quiz(copy)
                 .capacity(quizEntity.getCapacity())
                 .status(CompetitionStatus.WAITING)
                 .competitionMode(teamMode ? CompetitionMode.TEAM : CompetitionMode.INDIVIDUAL)
                 .maxTeamSize(teamMode ? request.getMaxTeamSize() : null)
                 .type(CompetitionType.QUIZ)
                 .build();

         return competitionRepository.save(competitionEntity);
    }

    @Override
    @Transactional
    public CompetitionEntity startCompetition(Long competitionId, UserEntity user) {
        CompetitionEntity competition = competitionRepository.findForUpdateById(competitionId)
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.NOT_FOUND, "Competition not found"));

        if (!competition.getHost().getId().equals(user.getId())) {
            throw new ResponseStatusException(
                    HttpStatus.FORBIDDEN, "Only the host can start the competition");
        }

        if(competition.getStatus() != CompetitionStatus.WAITING){
            throw new ResponseStatusException(
                    HttpStatus.CONFLICT, "Competition is not in waiting status");
        }

        if(participantRepository.countByCompetitionId(competitionId) == 0){
            throw new ResponseStatusException(
                    HttpStatus.CONFLICT, "Can't start. Competition is empty");
        }

        if(participantRepository.existsByCompetitionIdAndTeamIsNull(competitionId)
                && competition.getCompetitionMode() == CompetitionMode.TEAM){
            throw new ResponseStatusException(
                    HttpStatus.CONFLICT, "Joined member is not assigned to a team ");
        }

        if(competition.getType() == CompetitionType.FILE_TASK
                && !Instant.now().isBefore(competition.getTask().getDeadline())){
            throw new ResponseStatusException(
                    HttpStatus.CONFLICT, "Can't start. The deadline has already passed");
        }

        competition.setStatus(CompetitionStatus.IN_PROGRESS);
        competition.setCurrentQuestion(0);
        competition.setQuestionStartMoment(Instant.now());

        return competition;
    }

    @Override
    @Transactional
    public CompetitionEntity nextQuestion(Long competitionId, UserEntity user) {
        CompetitionEntity competition = competitionRepository.findForUpdateById(competitionId)
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.NOT_FOUND, "Competition not found"));

        if (!competition.getHost().getId().equals(user.getId())) {
            throw new ResponseStatusException(
                    HttpStatus.FORBIDDEN, "Only the host can move to next question!");
        }

        if(competition.getStatus() != CompetitionStatus.IN_PROGRESS){
            throw new ResponseStatusException(
                    HttpStatus.CONFLICT, "Competition is not in progress");
        }

        if(competition.getType() == CompetitionType.FILE_TASK){
            throw new ResponseStatusException(HttpStatus.CONFLICT, "Competition is not a quiz");
        }

        competition.setCurrentQuestion(competition.getCurrentQuestion() + 1);
        competition.setQuestionStartMoment(Instant.now());

        if(competition.getCurrentQuestion() >= competition.getQuiz().getQuestions().size())
            competition.setStatus(CompetitionStatus.FINISHED);

        return competition;
    }

    @Override
    @Transactional
    public CompetitionEntity finishCompetition(Long competitionId, UserEntity user) {
        CompetitionEntity competition = competitionRepository.findForUpdateById(competitionId)
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.NOT_FOUND, "Competition not found"));

        if (!competition.getHost().getId().equals(user.getId())) {
            throw new ResponseStatusException(
                    HttpStatus.FORBIDDEN, "Only the host can finish the competition");
        }

        if(competition.getType() != CompetitionType.FILE_TASK){
            throw new ResponseStatusException(HttpStatus.CONFLICT, "Competition is not a file task");
        }

        if(competition.getStatus() != CompetitionStatus.IN_PROGRESS){
            throw new ResponseStatusException(
                    HttpStatus.CONFLICT, "Competition is not in progress");
        }

        if(Instant.now().isBefore(competition.getTask().getDeadline())){
            throw new ResponseStatusException(
                    HttpStatus.CONFLICT, "Can't finish before the deadline");
        }

        if(submissionRepository.existsByCompetitionIdAndPointsIsNull(competitionId)){
            throw new ResponseStatusException(
                    HttpStatus.CONFLICT, "Some submissions are not graded yet");
        }

        competition.setStatus(CompetitionStatus.FINISHED);

        return competition;
    }

    @Override
    @Transactional
    public List<CompetitionEntity> getHostedCompetitions(UserEntity user) {
        return competitionRepository.findByHostIdOrderByIdDesc(user.getId());
    }

    @Override
    @Transactional
    public void deleteCompetition(Long competitionId, UserEntity user) {
        CompetitionEntity competition = competitionRepository.findForUpdateById(competitionId)
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.NOT_FOUND, "Competition not found"));

        if (!competition.getHost().getId().equals(user.getId())) {
            throw new ResponseStatusException(
                    HttpStatus.FORBIDDEN, "Only the host can delete competition!");
        }

        if(competition.getStatus() == CompetitionStatus.IN_PROGRESS){
            throw new ResponseStatusException(
                    HttpStatus.CONFLICT, "Competition in progress");
        }

        var quiz = competition.getQuiz();

        answerRepository.deleteAll(answerRepository.findAllByParticipantCompetitionId(competitionId));

        var submissions = submissionRepository.findAllByCompetitionIdOrderByIdAsc(competitionId);
        submissionRepository.deleteAll(submissions);

        participantRepository.deleteAll(participantRepository.findAllByCompetitionIdOrderByJoinedAtAscIdAsc(competitionId));

        teamRepository.deleteAll(teamRepository.findAllByCompetitionIdOrderByIdAsc(competitionId));

        competitionRepository.delete(competition);

        if(quiz != null) quizService.deleteCopy(quiz.getId());

        submissions.forEach(s -> fileStorage.delete(s.getStoredName()));
    }

    @Override
    @Transactional
    public CompetitionEntity updateCompetition(UpdateCompetitionRequest request, Long competitionId, UserEntity user) {
        CompetitionEntity competition = competitionRepository.findForUpdateById(competitionId)
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.NOT_FOUND, "Competition not found"));

        if (!competition.getHost().getId().equals(user.getId())) {
            throw new ResponseStatusException(
                    HttpStatus.FORBIDDEN, "Only the host can update competition!");
        }

        if(competition.getStatus() != CompetitionStatus.WAITING){
            throw new ResponseStatusException(
                    HttpStatus.CONFLICT, "Competition unable to edit");
        }

        if(request.getCapacity() < participantRepository.countByCompetitionId(competitionId)){
            throw new ResponseStatusException(
                    HttpStatus.CONFLICT, "Capacity doesn't support number of logged players");
        }

        competition.setCapacity(request.getCapacity());

        return competition;
    }

    private String generateUniqueCode() {
        String code;

        do {
            code = codeGenerator.generateCode(6); // TODO: CHANGE IF YOU WANT TO CHANGE CODE LENGTH
        } while (competitionRepository.existsByCode(code));

        return code;
    }
}
