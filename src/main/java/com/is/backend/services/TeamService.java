package com.is.backend.services;

import com.is.backend.domains.dto.competition.JoinCompetitionRequest;
import com.is.backend.domains.dto.team.CreateTeamRequest;
import com.is.backend.domains.dto.team.TeamDTO;
import com.is.backend.domains.entities.UserEntity;

public interface TeamService {

    TeamDTO createTeam(Long competitionId, UserEntity user, CreateTeamRequest request);
    TeamDTO join(JoinCompetitionRequest request, UserEntity user);

    void leaveTeam(Long competitionId, UserEntity user);
}
