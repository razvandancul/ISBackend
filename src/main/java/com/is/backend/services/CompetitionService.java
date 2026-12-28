package com.is.backend.services;

import com.is.backend.domains.entities.CompetitionEntity;
import com.is.backend.domains.entities.UserEntity;

public interface CompetitionService {
    CompetitionEntity createCompetition(Long quizId, UserEntity host);

    CompetitionEntity startCompetition(Long competitionId, UserEntity user);

    CompetitionEntity nextQuestion(Long competitionId, UserEntity user);
}
