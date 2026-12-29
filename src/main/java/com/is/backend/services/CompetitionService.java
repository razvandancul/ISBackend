package com.is.backend.services;

import com.is.backend.domains.dto.competition.CreateCompetitionRequest;
import com.is.backend.domains.dto.competition.UpdateCompetitionRequest;
import com.is.backend.domains.entities.CompetitionEntity;
import com.is.backend.domains.entities.UserEntity;

import java.util.List;

public interface CompetitionService {
    CompetitionEntity createCompetition(CreateCompetitionRequest request, UserEntity host);

    CompetitionEntity startCompetition(Long competitionId, UserEntity user);

    CompetitionEntity nextQuestion(Long competitionId, UserEntity user);

    CompetitionEntity finishCompetition(Long competitionId, UserEntity user);

    List<CompetitionEntity> getHostedCompetitions(UserEntity user);

    void deleteCompetition(Long competitionId, UserEntity user);

    CompetitionEntity updateCompetition(UpdateCompetitionRequest request, Long competitionId, UserEntity user);
}
