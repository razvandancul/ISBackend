package com.is.backend.domains.dto.competition;

import com.is.backend.domains.dto.team.LobbyTeamDTO;
import com.is.backend.domains.dto.user.UserDTO;
import com.is.backend.domains.entities.CompetitionMode;
import com.is.backend.domains.entities.CompetitionStatus;
import com.is.backend.domains.entities.CompetitionType;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.util.ArrayList;
import java.util.List;

@AllArgsConstructor
@NoArgsConstructor
@Builder
@Data
public class CompetitionLobbyDTO {
    private Long id;

    private String quizName;

    private String code;

    private int capacity;

    private CompetitionStatus status;

    private CompetitionMode mode;

    private Integer maxTeamSize;

    @Builder.Default
    private List<UserDTO> participants = new ArrayList<>();

    @Builder.Default
    private List<LobbyTeamDTO> teams = new ArrayList<>();

    private CompetitionType type;

    private Boolean powerUps;
}
