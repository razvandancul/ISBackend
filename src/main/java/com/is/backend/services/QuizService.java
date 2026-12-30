package com.is.backend.services;

import com.is.backend.domains.entities.QuizEntity;

import java.util.List;

public interface QuizService {
    QuizEntity createQuiz(QuizEntity quiz);

    List<QuizEntity> findByAuthor(Long authorId);

    QuizEntity findByIdAndAuthorId(Long id, Long authorId);

    QuizEntity updateQuiz(QuizEntity quiz, Long urlId, Long authorId);

    QuizEntity copyQuiz(QuizEntity quiz);

    void deleteQuiz(Long urlId, Long authorId);

    void deleteCopy(Long quizId);
}
