package com.is.backend.controllers;

import com.is.backend.domains.dto.competition.*;
import com.is.backend.domains.dto.game.LeaderboardEntryDTO;
import com.is.backend.domains.dto.game.ParticipantQuestionDTO;
import com.is.backend.domains.dto.game.SubmitAnswerRequest;
import com.is.backend.domains.dto.game.TeamLeaderboardEntryDTO;
import com.is.backend.domains.dto.statistics.CompetitionStatisticsDTO;
import com.is.backend.domains.dto.user.UserDTO;
import com.is.backend.domains.entities.CompetitionEntity;
import com.is.backend.domains.entities.CompetitionMode;
import com.is.backend.domains.entities.CompetitionType;
import com.is.backend.domains.entities.UserEntity;
import com.is.backend.services.CompetitionParticipantService;
import com.is.backend.services.CompetitionService;
import com.is.backend.services.UserService;
import jakarta.validation.Valid;
import org.hibernate.sql.Update;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@CrossOrigin(origins = "http://localhost:5173")
@RestController
public class CompetitionController {

    private final CompetitionService competitionService;
    private final CompetitionParticipantService participantService;
    private final UserService userService;

    public CompetitionController(CompetitionService competitionService,
                                 CompetitionParticipantService participantService,
                                 UserService userService) {
        this.competitionService = competitionService;
        this.participantService = participantService;
        this.userService = userService;
    }

    @PostMapping(path = "/competitions")
    public ResponseEntity<CompetitionDTO> createCompetition(@RequestBody @Valid CreateCompetitionRequest request, Authentication auth){
        UserEntity host = userService.findByEmail(auth.getName());

        CompetitionEntity entity = competitionService.createCompetition(request, host);

        return ResponseEntity.status(HttpStatus.CREATED)
                .body(toResponse(entity));
    }

    @PostMapping("/competitions/join")
    public ResponseEntity<CompetitionDTO> joinCompetition(
            @Valid @RequestBody JoinCompetitionRequest request, Authentication auth) {
        UserEntity user = userService.findByEmail(auth.getName());
        CompetitionEntity competition = participantService.joinCompetition(user, request.getCode());
        return ResponseEntity.ok(toResponse(competition));
    }

    @GetMapping("/competitions/{id}/lobby")
    public ResponseEntity<CompetitionLobbyDTO> getLobby(@PathVariable Long id, Authentication auth) {
        UserEntity user = userService.findByEmail(auth.getName());
        return ResponseEntity.ok(participantService.getLobby(id, user));
    }

    @PostMapping("/competitions/{id}/start")
    public ResponseEntity<CompetitionDTO> startCompetition(@PathVariable Long id, Authentication auth) {
        var user = userService.findByEmail(auth.getName());

        var comp = competitionService.startCompetition(id, user);

        return ResponseEntity.ok(toResponse(comp));
    }

    @GetMapping("/competitions/{id}/current-question")
    public ResponseEntity<ParticipantQuestionDTO> getCurrentQuestion(@PathVariable Long id, Authentication auth){
        var user = userService.findByEmail(auth.getName());

        var question = participantService.getCurrentQuestion(id, user);

        return ResponseEntity.ok(question);
    }

    @PostMapping("/competitions/{id}/answers")
    public ResponseEntity<Void> submitAnswer(@Valid @RequestBody SubmitAnswerRequest request,
                                             @PathVariable Long id, Authentication auth) {
        var user = userService.findByEmail(auth.getName());

        participantService.submitAnswer(id, user, request);

        return ResponseEntity.noContent().build();
    }

    @PostMapping("/competitions/{id}/power-ups/{powerUpId}/use")
    public ResponseEntity<ParticipantQuestionDTO> usePowerUp(@PathVariable Long id, @PathVariable Long powerUpId,
                                                             Authentication auth) {
        var user = userService.findByEmail(auth.getName());

        var question = participantService.usePowerUp(id, powerUpId, user);

        return ResponseEntity.ok(question);
    }

    @PostMapping("/competitions/{id}/next")
    public ResponseEntity<CompetitionDTO> nextQuestion(@PathVariable Long id, Authentication auth) {
        var user = userService.findByEmail(auth.getName());

        var comp = competitionService.nextQuestion(id, user);

        return ResponseEntity.ok(toResponse(comp));
    }

    @PostMapping("/competitions/{id}/finish")
    public ResponseEntity<CompetitionDTO> finishCompetition(@PathVariable Long id, Authentication auth) {
        var user = userService.findByEmail(auth.getName());

        var comp = competitionService.finishCompetition(id, user);

        return ResponseEntity.ok(toResponse(comp));
    }

    @GetMapping("/competitions/{id}/leaderboard")
    public ResponseEntity<List<LeaderboardEntryDTO>> getLeaderboard(@PathVariable Long id, Authentication auth) {
        UserEntity user = userService.findByEmail(auth.getName());

        return ResponseEntity.ok(participantService.getLeaderboard(id, user));
    }

    @GetMapping("/competitions/{id}/leaderboard/teams")
    public ResponseEntity<List<TeamLeaderboardEntryDTO>> getTeamLeaderboard(@PathVariable Long id, Authentication auth) {
        UserEntity user = userService.findByEmail(auth.getName());

        return ResponseEntity.ok(participantService.getTeamLeaderboard(id, user));
    }

    @GetMapping(path = "/competitions")
    public ResponseEntity<List<CompetitionDTO>> myCompetitions(Authentication auth){
        var user = userService.findByEmail(auth.getName());

        var competitions = competitionService.getHostedCompetitions(user)
                .stream()
                .map(c -> toResponse(c))
                .toList();

        return ResponseEntity.ok(competitions);
    }

    @GetMapping("/competitions/joined")
    public ResponseEntity<List<CompetitionDTO>> joinedCompetitions(Authentication auth) {
        var user = userService.findByEmail(auth.getName());

        var competitions = participantService.getJoinedCompetitions(user)
                .stream()
                .map(c -> toResponse(c))
                .toList();

        return ResponseEntity.ok(competitions);
    }

    @GetMapping(path = "/competitions/{id}/statistics")
    public ResponseEntity<CompetitionStatisticsDTO> getCompetitionStatistics(@PathVariable Long id,
                                                                             Authentication auth){
        var user = userService.findByEmail(auth.getName());

        return ResponseEntity.ok(participantService.getCompetitionStatistics(id, user));
    }

    @DeleteMapping("/competitions/{id}")
    public ResponseEntity<Void> deleteCompetition(@PathVariable Long id, Authentication auth) {
        var user = userService.findByEmail(auth.getName());

        competitionService.deleteCompetition(id, user);

        return ResponseEntity.noContent().build();
    }

    @PutMapping("/competitions/{id}")
    public ResponseEntity<CompetitionDTO> updateCompetition(@Valid @RequestBody UpdateCompetitionRequest request,
                                                            @PathVariable Long id, Authentication auth) {
        var user = userService.findByEmail(auth.getName());

        var comp = competitionService.updateCompetition(request, id, user);

        return ResponseEntity.ok(toResponse(comp));
    }

    private CompetitionDTO toResponse(CompetitionEntity entity) {
        return CompetitionDTO.builder()
                .id(entity.getId())
                .host(new UserDTO(
                        entity.getHost().getId(),
                        entity.getHost().getName()
                ))
                .quizId(entity.getQuiz() == null ? null : entity.getQuiz().getId())
                .quizName(entity.resolveName())
                .code(entity.getCode())
                .capacity(entity.getCapacity())
                .status(entity.getStatus())
                .createdAt(entity.getCreatedAt())
                // Competitions created before team mode existed have no mode saved.
                .mode(entity.getCompetitionMode() == null
                        ? CompetitionMode.INDIVIDUAL
                        : entity.getCompetitionMode())
                .maxTeamSize(entity.getMaxTeamSize())
                // Same for the type: older competitions are all quizzes.
                .type(entity.getType() == null
                        ? CompetitionType.QUIZ
                        : entity.getType())
                .powerUps(Boolean.TRUE.equals(entity.getPowerUps()))
                .build();
    }
}
