package com.is.backend.domains.dto.competition;

import com.is.backend.domains.entities.CompetitionMode;
import jakarta.validation.constraints.NotNull;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

@AllArgsConstructor
@NoArgsConstructor
@Builder
@Data
public class CreateCompetitionRequest {
    @NotNull
    private Long quizId;

    private CompetitionMode mode;

    private Integer maxTeamSize;

    private Boolean powerUps;
}
