package com.is.backend.services.impl;

import com.is.backend.domains.dto.task.CreateTaskRequest;
import com.is.backend.domains.dto.task.TaskDTO;
import com.is.backend.domains.entities.CompetitionEntity;
import com.is.backend.domains.entities.CompetitionMode;
import com.is.backend.domains.entities.CompetitionStatus;
import com.is.backend.domains.entities.CompetitionType;
import com.is.backend.domains.entities.TaskEntity;
import com.is.backend.domains.entities.UserEntity;
import com.is.backend.repositories.CompetitionParticipantRepository;
import com.is.backend.repositories.CompetitionRepository;
import com.is.backend.services.components.CodeGenerator;
import com.is.backend.services.TaskService;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import java.time.LocalDate;

@Service
public class TaskServiceImpl implements TaskService {

    private final CompetitionRepository competitions;
    private final CompetitionParticipantRepository participants;
    private final CodeGenerator codeGenerator;

    public TaskServiceImpl(CompetitionRepository competitions,
                           CompetitionParticipantRepository participants,
                           CodeGenerator codeGenerator) {
        this.competitions = competitions;
        this.participants = participants;
        this.codeGenerator = codeGenerator;
    }

    @Override
    @Transactional
    public TaskDTO createTask(UserEntity host, CreateTaskRequest request) {
        boolean teamMode = request.getMode() == CompetitionMode.TEAM;

        if (teamMode && (request.getMaxTeamSize() == null || request.getMaxTeamSize() < 2)) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Team size must be at least 2");
        }

        TaskEntity task = TaskEntity.builder()
                .title(request.getTitle().trim())
                .description(request.getDescription())
                .deadline(request.getDeadline())
                .build();

        // Saving the competition also saves the task, because of the cascade.
        CompetitionEntity competition = competitions.save(CompetitionEntity.builder()
                .type(CompetitionType.FILE_TASK)
                .task(task)
                .host(host)
                .code(generateUniqueCode())
                .createdAt(LocalDate.now())
                .capacity(request.getCapacity())
                .status(CompetitionStatus.WAITING)
                .competitionMode(teamMode ? CompetitionMode.TEAM : CompetitionMode.INDIVIDUAL)
                .maxTeamSize(teamMode ? request.getMaxTeamSize() : null)
                .build());

        return toDTO(competition);
    }

    @Override
    @Transactional(readOnly = true)
    public TaskDTO getTask(Long competitionId, UserEntity user) {
        CompetitionEntity competition = competitions.findById(competitionId)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Competition not found"));

        boolean isHost = competition.getHost().getId().equals(user.getId());

        if (!isHost && !participants.existsByCompetitionIdAndUserId(competitionId, user.getId())) {
            throw new ResponseStatusException(
                    HttpStatus.FORBIDDEN, "Only the host and participants can view the task");
        }

        if (competition.getType() != CompetitionType.FILE_TASK) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, "Competition is not a file task");
        }

        // Participants must not read the task before everybody can start working on it.
        if (!isHost && competition.getStatus() == CompetitionStatus.WAITING) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, "Competition has not started yet");
        }

        return toDTO(competition);
    }

    private TaskDTO toDTO(CompetitionEntity competition) {
        TaskEntity task = competition.getTask();

        return TaskDTO.builder()
                .competitionId(competition.getId())
                .title(task.getTitle())
                .description(task.getDescription())
                .deadline(task.getDeadline())
                .build();
    }

    private String generateUniqueCode() {
        String code;

        do {
            code = codeGenerator.generateCode(6);
        } while (competitions.existsByCode(code));

        return code;
    }
}
