package com.is.backend.domains.dto.game;

import com.fasterxml.jackson.annotation.JsonProperty;
import com.is.backend.domains.entities.PowerUpType;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.util.List;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class ParticipantQuestionDTO {

    private String id;

    @JsonProperty("questionText")
    private String text;

    private List<ParticipantVariantDTO> variants;

    private Integer questionNum;

    private Integer total;

    private Integer secondsRemaining;

    private List<PowerUpDTO> powerUps;

    // The card used on this question. Null means none.
    private PowerUpType activePowerUp;

    private String hiddenVariantId;
}
