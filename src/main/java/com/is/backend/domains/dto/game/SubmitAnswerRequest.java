package com.is.backend.domains.dto.game;

import jakarta.validation.constraints.NotBlank;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

@AllArgsConstructor
@NoArgsConstructor
@Builder
@Data
public class SubmitAnswerRequest {
    @NotBlank
    private String questionId;

    @NotBlank
    private String variantId;
}
