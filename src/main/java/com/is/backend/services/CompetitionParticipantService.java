package com.is.backend.services;

import com.is.backend.domains.dto.CompetitionLobbyDTO;
import com.is.backend.domains.dto.LeaderboardEntryDTO;
import com.is.backend.domains.dto.ParticipantQuestionDTO;
import com.is.backend.domains.dto.SubmitAnswerRequest;
import com.is.backend.domains.entities.CompetitionEntity;
import com.is.backend.domains.entities.UserEntity;

import java.util.List;

public interface CompetitionParticipantService {
    CompetitionEntity joinCompetition(UserEntity user, String gameCode);

    CompetitionLobbyDTO getLobby(Long competitionId, UserEntity user);

    ParticipantQuestionDTO getCurrentQuestion(Long competitionId, UserEntity user);

    void submitAnswer(Long competitionId, UserEntity user, SubmitAnswerRequest request);

    List<LeaderboardEntryDTO> getLeaderboard(Long competitionId, UserEntity user);
}
