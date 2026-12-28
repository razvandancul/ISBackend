package com.is.backend.services.impl;

import com.is.backend.domains.entities.CompetitionEntity;
import com.is.backend.domains.entities.CompetitionStatus;
import com.is.backend.domains.entities.UserEntity;
import com.is.backend.repositories.CompetitionParticipantRepository;
import com.is.backend.repositories.CompetitionRepository;
import com.is.backend.services.CompetitionService;
import com.is.backend.services.QuizService;
import jakarta.transaction.Transactional;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.web.server.ResponseStatusException;

import java.security.SecureRandom;
import java.time.Instant;
import java.time.LocalDate;
import java.util.List;

@Service
public class CompetitionServiceImpl implements CompetitionService {

    private final CompetitionRepository competitionRepository;
    private final QuizService quizService;
    private final CompetitionParticipantRepository participantRepository;

    private static final String CHARS = "ABCDEFGHJKLMNPQRSTUVWXYZ23456789";
    private static final SecureRandom RANDOM = new SecureRandom();

    public CompetitionServiceImpl(CompetitionRepository competitionRepository, QuizService quizService, CompetitionParticipantRepository participantRepository) {
        this.competitionRepository = competitionRepository;
        this.quizService = quizService;
        this.participantRepository = participantRepository;
    }

    @Override
    @Transactional
    public CompetitionEntity createCompetition(Long quizId, UserEntity host) {
         var quizEntity = quizService.findByIdAndAuthorId(quizId, host.getId());

         CompetitionEntity competitionEntity = CompetitionEntity.builder()
                 .code(generateCode(6)) // TODO: CHANGE IF YOU WANT TO CHANGE CODE LENGTH
                 .createdAt(LocalDate.now())
                 .host(host)
                 .quiz(quizEntity)
                 .capacity(quizEntity.getCapacity())
                 .status(CompetitionStatus.WAITING)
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

        competition.setCurrentQuestion(competition.getCurrentQuestion() + 1);
        competition.setQuestionStartMoment(Instant.now());

        if(competition.getCurrentQuestion() >= competition.getQuiz().getQuestions().size())
            competition.setStatus(CompetitionStatus.FINISHED);

        return competition;
    }

    @Override
    @Transactional
    public List<CompetitionEntity> getHostedCompetitions(UserEntity user) {
        return competitionRepository.findByHostIdOrderByIdDesc(user.getId());
    }

    private String generateCode(int length){
        StringBuilder code = new StringBuilder(length);

        for (int i = 0; i < length; i++) {
            int index = RANDOM.nextInt(CHARS.length());
            code.append(CHARS.charAt(index));
        }

        String genCode = code.toString();

        if (competitionRepository.existsByCode(genCode))
            return generateCode(length);
        else return genCode;
    }
}
