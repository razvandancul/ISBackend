package com.is.backend.domains.dto.quiz;


import com.fasterxml.jackson.annotation.JsonProperty;
import jakarta.validation.Valid;
import jakarta.validation.constraints.*;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.util.List;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class QuizDTO {

    private Long id;

    @NotBlank
    private String name;

    @NotNull
    private Long authorId;

    @JsonProperty("numOfPlayers")
    @NotNull
    @Min(value = 1)
    @Max(value = 30)
    private int capacity;

    @NotEmpty
    @Valid
    private List<@NotNull QuestionDTO> questions;
}
