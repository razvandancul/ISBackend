package com.is.backend.services.impl;

import com.is.backend.domains.dto.competition.JoinCompetitionRequest;
import com.is.backend.domains.dto.team.CreateTeamRequest;
import com.is.backend.domains.dto.team.TeamDTO;
import com.is.backend.domains.entities.CompetitionEntity;
import com.is.backend.domains.entities.CompetitionMode;
import com.is.backend.domains.entities.CompetitionParticipantEntity;
import com.is.backend.domains.entities.CompetitionStatus;
import com.is.backend.domains.entities.TeamEntity;
import com.is.backend.domains.entities.UserEntity;
import com.is.backend.repositories.CompetitionParticipantRepository;
import com.is.backend.repositories.CompetitionRepository;
import com.is.backend.repositories.MessageRepository;
import com.is.backend.repositories.TeamRepository;
import com.is.backend.services.components.CodeGenerator;
import com.is.backend.services.TeamService;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import java.util.Locale;
import java.util.Objects;

@Service
public class TeamServiceImpl implements TeamService {

    private final TeamRepository teams;
    private final CompetitionRepository competitions;
    private final CompetitionParticipantRepository participants;
    private final CodeGenerator codeGenerator;
    private final MessageRepository messages;

    public TeamServiceImpl(TeamRepository teams, CompetitionRepository competitions,
                           CompetitionParticipantRepository participants, CodeGenerator codeGenerator, MessageRepository messages) {
        this.teams = teams;
        this.competitions = competitions;
        this.participants = participants;
        this.codeGenerator = codeGenerator;
        this.messages = messages;
    }

    @Override
    @Transactional
    public TeamDTO createTeam(Long competitionId, UserEntity user, CreateTeamRequest request) {
        CompetitionEntity competition = competitions.findForUpdateById(competitionId)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Competition not found"));

        var participant = participants.findByCompetitionIdAndUserId(competitionId, user.getId())
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.FORBIDDEN, "Only participants can create a team"));

        if (competition.getCompetitionMode() != CompetitionMode.TEAM) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, "Competition is not in team mode");
        }

        if (competition.getStatus() != CompetitionStatus.WAITING) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, "Competition is no longer waiting");
        }

        if (participant.getTeam() != null) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, "You are already in a team");
        }

        String name = request.getName().trim();

        if (teams.existsByCompetitionIdAndName(competitionId, name)) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, "Team name is already taken");
        }

        TeamEntity team = teams.save(TeamEntity.builder()
                .competition(competition)
                .name(name)
                .code(generateUniqueCode())
                .build());

        participant.setTeam(team);

        return toDTO(team);
    }

    @Override
    @Transactional
    public TeamDTO join(JoinCompetitionRequest request, UserEntity user) {
        var team = teams.findByCode(request.getCode().toUpperCase(Locale.ROOT))
                .orElseThrow(() ->
                        new ResponseStatusException(HttpStatus.NOT_FOUND, "Team not found"));

        CompetitionEntity competition = competitions.findForUpdateById(team.getCompetition().getId())
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Competition not found"));

        if(Objects.equals(user.getId(), competition.getHost().getId())){
            throw new ResponseStatusException(
                    HttpStatus.FORBIDDEN, "Host is not allowed to join a team");
        }

        if (competition.getStatus() != CompetitionStatus.WAITING) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, "Competition is no longer waiting");
        }

        if(competition.getMaxTeamSize() <= participants.countByCompetitionIdAndTeamId(competition.getId(), team.getId())){
            throw new ResponseStatusException(HttpStatus.CONFLICT, "Team is full");
        }

        var participant = participants
                .findByCompetitionIdAndUserId(competition.getId(), user.getId())
                .orElse(null);

        if (participant != null) {
            if (participant.getTeam() != null) {
                throw new ResponseStatusException(HttpStatus.CONFLICT, "Participant already in a team");
            }

            participant.setTeam(team);
        } else {
            if (participants.countByCompetitionId(competition.getId()) >= competition.getCapacity()) {
                throw new ResponseStatusException(HttpStatus.CONFLICT, "Competition is full");
            }

            participants.save(CompetitionParticipantEntity.builder()
                    .competition(competition)
                    .user(user)
                    .team(team)
                    .build());
        }

        return toDTO(team);
    }

    @Override
    @Transactional
    public void leaveTeam(Long competitionId, UserEntity user) {
        CompetitionEntity competition = competitions.findForUpdateById(competitionId)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Competition not found"));

        var participant = participants.findByCompetitionIdAndUserId(competitionId, user.getId())
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.FORBIDDEN, "Only participants can leave a team"));

        if (competition.getStatus() != CompetitionStatus.WAITING) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, "Competition is no longer waiting");
        }

        TeamEntity team = participant.getTeam();

        if (team == null) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, "You are not in a team");
        }

        participant.setTeam(null);

        // The last member left, so the team disappears.
        if (participants.countByCompetitionIdAndTeamId(competitionId, team.getId()) == 0) {
            messages.deleteAll(messages.findAllByTeamId(team.getId()));

            teams.delete(team);
        }
    }

    private TeamDTO toDTO(TeamEntity team) {
        return TeamDTO.builder()
                .id(team.getId())
                .competitionId(team.getCompetition().getId())
                .name(team.getName())
                .code(team.getCode())
                .build();
    }



    private String generateUniqueCode() {
        String code;

        do {
            code = codeGenerator.generateCode(6);
        } while (teams.existsByCode(code));

        return code;
    }
}
