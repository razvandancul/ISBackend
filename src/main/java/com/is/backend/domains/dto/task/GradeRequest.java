package com.is.backend.domains.dto.task;

import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

@NoArgsConstructor
@AllArgsConstructor
@Data
@Builder
public class GradeRequest {

    @NotNull
    @Min(value = 0)
    @Max(value = 100)
    private Integer points;

    @Size(max = 2000)
    private String feedback;
}
