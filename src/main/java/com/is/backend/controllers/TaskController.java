package com.is.backend.controllers;

import com.is.backend.domains.dto.task.CreateTaskRequest;
import com.is.backend.domains.dto.task.SubmissionDTO;
import com.is.backend.domains.dto.task.TaskDTO;
import com.is.backend.services.CompetitionParticipantService;
import com.is.backend.services.TaskService;
import com.is.backend.services.UserService;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;

@RestController
public class TaskController {

    private final TaskService taskService;
    private final CompetitionParticipantService participantService;
    private final UserService userService;

    public TaskController(TaskService taskService, CompetitionParticipantService participantService,
                          UserService userService) {
        this.taskService = taskService;
        this.participantService = participantService;
        this.userService = userService;
    }

    @PostMapping("/competitions/tasks")
    public ResponseEntity<TaskDTO> createTask(@Valid @RequestBody CreateTaskRequest request,
                                              Authentication auth){
        var user = userService.findByEmail(auth.getName());

        return ResponseEntity.status(HttpStatus.CREATED)
                .body(taskService.createTask(user, request));
    }

    @GetMapping("/competitions/{id}/task")
    public ResponseEntity<TaskDTO> getTask(@PathVariable Long id, Authentication auth) {
        var user = userService.findByEmail(auth.getName());

        return ResponseEntity.ok(taskService.getTask(id, user));
    }

    @PostMapping("/competitions/{id}/submission")
    public ResponseEntity<SubmissionDTO> submit(@RequestParam("file") MultipartFile file,
                                                @PathVariable Long id,
                                                Authentication auth){
        var user = userService.findByEmail(auth.getName());

        return ResponseEntity.ok(participantService.sendSubmission(file, id, user));
    }
}
