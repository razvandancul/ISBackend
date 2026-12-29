package com.is.backend.domains.entities;


import jakarta.persistence.*;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.Instant;

@Entity
@NoArgsConstructor
@AllArgsConstructor
@Data
@Builder
public class SubmissionEntity {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne
    @JoinColumn(name = "competition_id", nullable = false)
    private CompetitionEntity competition;

    @OneToOne
    @JoinColumn(name = "participant_id", nullable = false)
    private CompetitionParticipantEntity sender;

    @OneToOne
    @JoinColumn(name = "team_id")
    private TeamEntity team;

    private String originalName;

    private String storedName;

    private Long size;

    private Instant submittedAt;

    private Integer points;

    @Column(columnDefinition = "text")
    private String feedback;
}
