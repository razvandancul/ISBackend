package com.is.backend.domains.dto.game;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

@AllArgsConstructor
@NoArgsConstructor
@Builder
@Data
public class TeamLeaderboardEntryDTO {

    private Long teamId;

    private String teamName;

    private Integer totalPoints;

    private Integer correctAnswers;
}
