package com.is.backend.services;

import com.is.backend.domains.dto.task.CreateTaskRequest;
import com.is.backend.domains.dto.task.TaskDTO;
import com.is.backend.domains.entities.UserEntity;

public interface TaskService {

    TaskDTO createTask(UserEntity host, CreateTaskRequest request);

    TaskDTO getTask(Long competitionId, UserEntity user);
}
