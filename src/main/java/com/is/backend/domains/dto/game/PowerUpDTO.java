package com.is.backend.domains.dto.game;


import com.is.backend.domains.entities.PowerUpType;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

@AllArgsConstructor
@NoArgsConstructor
@Builder
@Data
public class PowerUpDTO {

    private Long id;

    private PowerUpType type;

    private boolean used;
}
