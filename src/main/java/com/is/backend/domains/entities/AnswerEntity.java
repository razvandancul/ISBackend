package com.is.backend.domains.entities;

import jakarta.persistence.*;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.Instant;

@AllArgsConstructor
@NoArgsConstructor
@Entity
@Table(uniqueConstraints = @UniqueConstraint(
        name = "uk_answer_participant_question",
        columnNames = {"participant_id", "question_id"}))
@Builder
@Data
public class AnswerEntity {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "participant_id", nullable = false)
    private CompetitionParticipantEntity participant;

    // Plain IDs, not relations, so old answers do not block editing the quiz later.
    @Column(name = "question_id", nullable = false)
    private String questionId;

    @Column(name = "variant_id", nullable = false)
    private String variantId;

    @Column(nullable = false)
    private boolean correct;

    @Column(nullable = false)
    private int points;

    @Column(name = "answered_at", nullable = false)
    private Instant answeredAt;
}
