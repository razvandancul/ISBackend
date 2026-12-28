package com.is.backend.domains.dto.statistics;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.util.List;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class QuestionStatisticsDTO {

    private String id;

    private String text;

    private Integer answeredCount;

    private Integer correctCount;

    private Integer correctPct;

    private List<VariantStatisticsDTO> variants;
}
