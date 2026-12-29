package com.is.backend.controllers;

import com.is.backend.domains.dto.task.CreateTaskRequest;
import com.is.backend.domains.dto.task.GradeRequest;
import com.is.backend.domains.dto.task.SubmissionDTO;
import com.is.backend.domains.dto.task.TaskDTO;
import com.is.backend.services.CompetitionParticipantService;
import com.is.backend.services.TaskService;
import com.is.backend.services.UserService;
import jakarta.validation.Valid;
import org.springframework.core.io.Resource;
import org.springframework.http.ContentDisposition;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;

import java.nio.charset.StandardCharsets;
import java.util.List;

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

    @GetMapping("/competitions/{id}/submissions")
    public ResponseEntity<List<SubmissionDTO>> getAllSubmissions(@PathVariable Long id,
                                                      Authentication auth) {
        var user = userService.findByEmail(auth.getName());

        return ResponseEntity.ok(participantService.getSubmissions(id, user));
    }

    @GetMapping("/competitions/{id}/submission")
    public ResponseEntity<SubmissionDTO> getMySubmission(@PathVariable Long id,
                                                                 Authentication auth) {
        var user = userService.findByEmail(auth.getName());
        var submission = participantService.getMySubmission(id, user);

        return submission == null
                ? ResponseEntity.noContent().build()
                : ResponseEntity.ok(submission);
    }

    @GetMapping("/submissions/{id}/file")
    public ResponseEntity<Resource> downloadSubmission(@PathVariable Long id, Authentication auth) {
        var user = userService.findByEmail(auth.getName());

        var file = participantService.getSubmissionFile(id, user);

        var disposition = ContentDisposition.attachment()
                .filename(file.originalName(), StandardCharsets.UTF_8)
                .build();

        return ResponseEntity.ok()
                .contentType(MediaType.APPLICATION_OCTET_STREAM)
                .header(HttpHeaders.CONTENT_DISPOSITION, disposition.toString())
                .body(file.resource());
    }

    @PutMapping("/submissions/{id}/grade")
    public ResponseEntity<SubmissionDTO> gradeSubmission(@Valid @RequestBody GradeRequest request,
                                            @PathVariable Long id,
                                            Authentication auth){
        var user = userService.findByEmail(auth.getName());

        return ResponseEntity.ok(participantService.gradeSubmission(request, id, user));
    }

}
