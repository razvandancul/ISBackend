package com.is.backend.domains.dto.competition;

import com.is.backend.domains.dto.user.UserDTO;
import com.is.backend.domains.entities.CompetitionMode;
import com.is.backend.domains.entities.CompetitionStatus;
import com.is.backend.domains.entities.CompetitionType;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.LocalDate;

@AllArgsConstructor
@NoArgsConstructor
@Builder
@Data
public class CompetitionDTO {
    private Long id;

    private UserDTO host;

    private Long quizId;

    private String quizName;

    private String code;

    private int capacity;

    private CompetitionStatus status;

    private LocalDate createdAt;

    private CompetitionMode mode;

    private Integer maxTeamSize;

    private CompetitionType type;

    private Boolean powerUps;
}
