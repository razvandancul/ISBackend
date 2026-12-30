package com.is.backend.domains.dto.task;

import com.is.backend.domains.entities.CompetitionMode;
import jakarta.validation.constraints.Future;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.Instant;

@NoArgsConstructor
@AllArgsConstructor
@Data
@Builder
public class CreateTaskRequest {

    @NotBlank
    @Size(max = 100)
    private String title;

    @NotBlank
    private String description;

    @NotNull
    @Future
    private Instant deadline;

    @NotNull
    @Min(value = 1)
    @Max(value = 30)
    private Integer capacity;

    // Optional: a missing mode means individual. The team size is checked only for teams.
    private CompetitionMode mode;

    private Integer maxTeamSize;
}
