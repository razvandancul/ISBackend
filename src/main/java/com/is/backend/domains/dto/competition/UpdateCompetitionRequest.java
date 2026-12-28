package com.is.backend.domains.dto.competition;

import jakarta.validation.constraints.*;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

@AllArgsConstructor
@NoArgsConstructor
@Builder
@Data
public class UpdateCompetitionRequest {
    @NotNull
    @Min(value = 1)
    @Max(value = 30)
    private Integer capacity;
}
