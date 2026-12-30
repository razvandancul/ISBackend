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
public class CompetitionStatisticsDTO {

    private Integer participantNumber;

    private Double meanPoints;

    private List<QuestionStatisticsDTO> questionStatistics;
}
