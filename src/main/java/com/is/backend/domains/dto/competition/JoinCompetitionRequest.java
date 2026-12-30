package com.is.backend.domains.dto.competition;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

@AllArgsConstructor
@NoArgsConstructor
@Builder
@Data
public class JoinCompetitionRequest {
    @NotBlank
    @Pattern(regexp = "[A-Za-z0-9]{6}")
    private String code;
}
