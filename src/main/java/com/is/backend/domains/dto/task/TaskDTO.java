package com.is.backend.domains.dto.task;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.Instant;

@NoArgsConstructor
@AllArgsConstructor
@Data
@Builder
public class TaskDTO {

    private Long competitionId;

    private String title;

    private String description;

    private Instant deadline;
}
