package com.is.backend.domains.dto.competition;

import com.is.backend.domains.dto.user.UserDTO;
import com.is.backend.domains.entities.CompetitionStatus;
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

    @Builder.Default
    private List<UserDTO> participants = new ArrayList<>();
}
