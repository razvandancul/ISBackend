package com.is.backend.domains.dto.statistics;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class VariantStatisticsDTO {

    private String id;

    private String text;

    private Boolean correct;

    private Integer chosenCount;
}
