package com.is.backend.services;

import com.is.backend.domains.dto.competition.CompetitionLobbyDTO;
import com.is.backend.domains.dto.game.LeaderboardEntryDTO;
import com.is.backend.domains.dto.game.ParticipantQuestionDTO;
import com.is.backend.domains.dto.game.SubmitAnswerRequest;
import com.is.backend.domains.dto.game.TeamLeaderboardEntryDTO;
import com.is.backend.domains.dto.statistics.CompetitionStatisticsDTO;
import com.is.backend.domains.dto.task.GradeRequest;
import com.is.backend.domains.dto.task.SubmissionDTO;
import com.is.backend.domains.dto.task.SubmissionFile;
import com.is.backend.domains.entities.CompetitionEntity;
import com.is.backend.domains.entities.UserEntity;
import org.springframework.web.multipart.MultipartFile;

import java.util.List;

public interface CompetitionParticipantService {
    CompetitionEntity joinCompetition(UserEntity user, String gameCode);

    List<CompetitionEntity> getJoinedCompetitions(UserEntity user);

    CompetitionLobbyDTO getLobby(Long competitionId, UserEntity user);

    ParticipantQuestionDTO getCurrentQuestion(Long competitionId, UserEntity user);

    void submitAnswer(Long competitionId, UserEntity user, SubmitAnswerRequest request);

    List<LeaderboardEntryDTO> getLeaderboard(Long competitionId, UserEntity user);

    List<TeamLeaderboardEntryDTO> getTeamLeaderboard(Long competitionId, UserEntity user);

    CompetitionStatisticsDTO getCompetitionStatistics(Long competitionId, UserEntity user);

    SubmissionDTO sendSubmission(MultipartFile file, Long competitionId, UserEntity user);

    List<SubmissionDTO> getSubmissions(Long competitionId, UserEntity user);

    // Null when nothing was submitted yet.
    SubmissionDTO getMySubmission(Long competitionId, UserEntity user);

    SubmissionFile getSubmissionFile(Long submissionId, UserEntity user);

    SubmissionDTO gradeSubmission(GradeRequest request, Long submissionId, UserEntity user);

    ParticipantQuestionDTO usePowerUp(Long competitionId, Long powerUpId, UserEntity user);
}
