package com.is.backend.domains.dto.quiz;


import com.fasterxml.jackson.annotation.JsonProperty;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.util.List;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class QuestionDTO {

    @NotNull
    private String id;

    @JsonProperty("questionText")
    @NotEmpty
    private String text;

    @NotEmpty
    @Valid
    @Size(min = 2)
    private List<@NotNull VariantDTO> variants;
}
