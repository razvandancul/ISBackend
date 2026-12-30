package com.is.backend.domains.dto.team;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

@AllArgsConstructor
@NoArgsConstructor
@Builder
@Data
public class TeamDTO {

    private Long id;

    private Long competitionId;

    private String name;

    private String code;
}
