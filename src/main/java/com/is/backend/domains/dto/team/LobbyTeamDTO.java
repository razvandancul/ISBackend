package com.is.backend.domains.dto.team;

import com.is.backend.domains.dto.user.UserDTO;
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
public class LobbyTeamDTO {

    private Long id;

    private String name;

    // Only filled in for members of this team, null for everyone else.
    private String code;

    @Builder.Default
    private List<UserDTO> members = new ArrayList<>();
}
