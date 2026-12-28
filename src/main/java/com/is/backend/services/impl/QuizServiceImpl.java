package com.is.backend.services.impl;

import com.is.backend.domains.entities.CompetitionStatus;
import com.is.backend.domains.entities.QuestionEntity;
import com.is.backend.domains.entities.QuizEntity;
import com.is.backend.domains.entities.VariantEntity;
import com.is.backend.repositories.CompetitionRepository;
import com.is.backend.repositories.QuestionRepository;
import com.is.backend.repositories.QuizRepository;
import com.is.backend.repositories.VariantRepository;
import com.is.backend.services.QuizService;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import java.util.*;

@Service
public class QuizServiceImpl implements QuizService {

    private final QuizRepository quizRepository;
    private final QuestionRepository questionRepository;
    private final VariantRepository variantRepository;
    private final CompetitionRepository competitionRepository;

    public QuizServiceImpl(QuizRepository quizRepository,
                           QuestionRepository questionRepository,
                           VariantRepository variantRepository, CompetitionRepository competitionRepository) {
        this.quizRepository = quizRepository;
        this.questionRepository = questionRepository;
        this.variantRepository = variantRepository;
        this.competitionRepository = competitionRepository;
    }

    @Override
    @Transactional
    public QuizEntity createQuiz(QuizEntity quiz) {
        // A new quiz has no saved questions to compare with.
        QuizEntity empty = QuizEntity.builder().questions(List.of()).build();
        validateQuestions(empty, quiz.getQuestions());

        return quizRepository.save(quiz);
    }

    @Override
    public List<QuizEntity> findByAuthor(Long authorId) {
        return quizRepository.findByAuthorId(authorId);
    }

    @Override
    public QuizEntity findByIdAndAuthorId(Long id, Long authorId) {
        return quizRepository.findByIdAndAuthorId(id, authorId)
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.NOT_FOUND, "Quiz not found"));
    }

    @Override
    public QuizEntity copyQuiz(QuizEntity quiz) {
        List<QuestionEntity> newQuestions = new ArrayList<>();

        for(var q : quiz.getQuestions()){
            List<VariantEntity> newVariants = new ArrayList<>();

            for(var v : q.getVariants()){
                newVariants.add(VariantEntity.builder()
                        .id(UUID.randomUUID().toString())
                        .text(v.getText())
                        .correct(v.getCorrect())
                        .build()
                );
            }

            newQuestions.add(QuestionEntity.builder()
                    .id(UUID.randomUUID().toString())
                    .text(q.getText())
                    .variants(newVariants)
                    .build()
            );
        }

        // left author on null have a distinction between copies and real quizzes
        var copy = QuizEntity.builder()
                .name(quiz.getName())
                .capacity(quiz.getCapacity())
                .questions(newQuestions)
                .build();

        quizRepository.save(copy);

        return copy;
    }

    @Override
    @Transactional
    public QuizEntity updateQuiz(QuizEntity request, Long urlId, Long authorId) {
        QuizEntity quiz = findByIdAndAuthorId(urlId, authorId);

        checkActiveCompetitions(urlId);

        validateQuestions(quiz, request.getQuestions());

        quiz.setName(request.getName());
        quiz.setCapacity(request.getCapacity());
        updateQuestions(quiz, request.getQuestions());

        return quiz;
    }

    private void validateQuestions(QuizEntity quiz, List<QuestionEntity> requests) {
        if (requests == null || requests.isEmpty()) {
            throw badRequest("Quiz must contain at least one question");
        }

        Map<String, QuestionEntity> existingQuestions = new HashMap<>();
        for (QuestionEntity question : quiz.getQuestions()) {
            existingQuestions.put(question.getId(), question);
        }

        Set<String> questionIds = new HashSet<>();
        Set<String> variantIds = new HashSet<>();

        for (QuestionEntity request : requests) {
            if (request == null || request.getId() == null || request.getId().isBlank()) {
                throw badRequest("Question ID is required");
            }
            if (!questionIds.add(request.getId())) {
                throw badRequest("Duplicate question ID");
            }
            if (request.getText() == null || request.getText().isBlank()) {
                throw badRequest("Question text is required");
            }

            QuestionEntity existing = existingQuestions.get(request.getId());
            if (existing == null && questionRepository.existsById(request.getId())) {
                throw badRequest("Question belongs to another quiz");
            }

            if (request.getVariants() == null || request.getVariants().size() < 2) {
                throw badRequest("Question must contain at least two variants");
            }

            Set<String> existingVariantIds = new HashSet<>();
            if (existing != null) {
                for (VariantEntity variant : existing.getVariants()) {
                    existingVariantIds.add(variant.getId());
                }
            }

            int correctCount = 0;
            for (VariantEntity variant : request.getVariants()) {
                if (variant == null || variant.getId() == null || variant.getId().isBlank()) {
                    throw badRequest("Variant ID is required");
                }
                if (!variantIds.add(variant.getId())) {
                    throw badRequest("Duplicate variant ID");
                }
                if (variant.getText() == null || variant.getText().isBlank()
                        || variant.getCorrect() == null) {
                    throw badRequest("Variant text and correctness are required");
                }
                if (!existingVariantIds.contains(variant.getId())
                        && variantRepository.existsById(variant.getId())) {
                    throw badRequest("Variant belongs to another question");
                }
                if (Boolean.TRUE.equals(variant.getCorrect())) {
                    correctCount++;
                }
            }

            if (correctCount != 1) {
                throw badRequest("Each question must have exactly one correct variant");
            }
        }
    }

    private void updateQuestions(QuizEntity quiz, List<QuestionEntity> requests) {
        Map<String, QuestionEntity> existingById = new HashMap<>();
        for (QuestionEntity question : quiz.getQuestions()) {
            existingById.put(question.getId(), question);
        }

        List<QuestionEntity> updatedQuestions = new ArrayList<>();
        for (QuestionEntity request : requests) {
            QuestionEntity question = existingById.get(request.getId());
            if (question == null) {
                question = new QuestionEntity();
                question.setId(request.getId());
                question.setVariants(new ArrayList<>());
            }

            question.setText(request.getText());
            updateVariants(question, request.getVariants());
            updatedQuestions.add(question);
        }

        quiz.getQuestions().clear();
        quiz.getQuestions().addAll(updatedQuestions);
    }

    private void updateVariants(QuestionEntity question, List<VariantEntity> requests) {
        Map<String, VariantEntity> existingById = new HashMap<>();
        for (VariantEntity variant : question.getVariants()) {
            existingById.put(variant.getId(), variant);
        }

        List<VariantEntity> updatedVariants = new ArrayList<>();
        for (VariantEntity request : requests) {
            VariantEntity variant = existingById.get(request.getId());
            if (variant == null) {
                variant = new VariantEntity();
                variant.setId(request.getId());
            }

            variant.setText(request.getText());
            variant.setCorrect(request.getCorrect());
            updatedVariants.add(variant);
        }

        question.getVariants().clear();
        question.getVariants().addAll(updatedVariants);
    }

    @Override
    public void deleteQuiz(Long urlId, Long authorId) {
        QuizEntity quiz = findByIdAndAuthorId(urlId, authorId);

        // Finished competitions still need the quiz for their results.
        if (competitionRepository.existsByQuizId(urlId)) {
            throw new ResponseStatusException(
                    HttpStatus.CONFLICT, "Quiz was used in a competition and cannot be deleted");
        }

        quizRepository.deleteById(quiz.getId());
    }

    @Override
    public void deleteCopy(Long quizId) {
        var quiz = quizRepository.findById(quizId)
                .orElseThrow(() -> new ResponseStatusException(
                HttpStatus.NOT_FOUND, "Quiz not found"));

        // Older competitions use the original quiz, which has an author and must stay.
        if (quiz.getAuthor() == null) {
            quizRepository.delete(quiz);
        }
    }

    private ResponseStatusException badRequest(String message) {
        return new ResponseStatusException(HttpStatus.BAD_REQUEST, message);
    }

    private void checkActiveCompetitions(Long quizId) {
        if (competitionRepository.existsByQuizIdAndStatusIn(
                quizId,
                List.of(CompetitionStatus.WAITING,
                        CompetitionStatus.IN_PROGRESS))) {

            throw new ResponseStatusException(
                    HttpStatus.CONFLICT,
                    "Quiz is currently used in a competition"
            );
        }
    }
}
