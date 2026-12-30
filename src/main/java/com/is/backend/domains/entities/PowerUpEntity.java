package com.is.backend.domains.entities;

import jakarta.persistence.*;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

@Entity
@NoArgsConstructor
@AllArgsConstructor
@Data
@Builder
public class PowerUpEntity {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "participant_id", nullable = false)
    private CompetitionParticipantEntity participant;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    private PowerUpType type;

    // The question it was used on. Null means it was not used yet.
    private String usedQuestionId;

    // Only for REMOVE_WRONG
    private String hiddenVariantId;
}
