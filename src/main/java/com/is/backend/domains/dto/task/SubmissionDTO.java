package com.is.backend.domains.dto.task;

import com.is.backend.domains.dto.user.UserDTO;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.Instant;

@NoArgsConstructor
@AllArgsConstructor
@Data
@Builder
public class SubmissionDTO {

    private Long id;

    private UserDTO sender;

    // Null in individual mode.
    private String teamName;

    private String originalName;

    private Long size;

    private Instant submittedAt;

    private Integer points;

    private String feedback;
}
