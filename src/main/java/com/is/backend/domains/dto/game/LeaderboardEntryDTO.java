package com.is.backend.domains.dto.game;


import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

@AllArgsConstructor
@NoArgsConstructor
@Builder
@Data
public class LeaderboardEntryDTO {

    private Long userId;

    private String participantName;

    private Integer totalPoints;

    private Integer correctAnswers;
}
