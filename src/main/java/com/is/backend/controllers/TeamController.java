package com.is.backend.controllers;

import com.is.backend.domains.dto.competition.JoinCompetitionRequest;
import com.is.backend.domains.dto.team.CreateTeamRequest;
import com.is.backend.domains.dto.team.TeamDTO;
import com.is.backend.services.TeamService;
import com.is.backend.services.UserService;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RestController;

@RestController
public class TeamController {

    private final TeamService teamService;
    private final UserService userService;

    public TeamController(TeamService teamService, UserService userService) {
        this.teamService = teamService;
        this.userService = userService;
    }

    @PostMapping("/competitions/{id}/teams")
    public ResponseEntity<TeamDTO> createTeam(@PathVariable Long id,
                                              @Valid @RequestBody CreateTeamRequest request,
                                              Authentication auth) {
        var user = userService.findByEmail(auth.getName());

        return ResponseEntity.status(HttpStatus.CREATED)
                .body(teamService.createTeam(id, user, request));
    }

    @PostMapping("/teams/join")
    public ResponseEntity<TeamDTO> joinTeam(@Valid @RequestBody JoinCompetitionRequest request,
                                            Authentication auth){
        var user = userService.findByEmail(auth.getName());

        return ResponseEntity.ok(teamService.join(request, user));
    }

    @DeleteMapping("/competitions/{id}/team")
    public ResponseEntity<Void> leaveTeam(@PathVariable Long id, Authentication auth) {
        var user = userService.findByEmail(auth.getName());

        teamService.leaveTeam(id, user);

        return ResponseEntity.noContent().build();
    }
}
