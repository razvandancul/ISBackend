package com.is.backend.domains.entities;


import jakarta.persistence.*;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.Instant;
import java.time.LocalDate;

@Entity
@NoArgsConstructor
@AllArgsConstructor
@Data
@Builder
public class CompetitionEntity {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne
    @JoinColumn(name = "host_id", nullable = false)
    private UserEntity host;

    @ManyToOne
    @JoinColumn(name = "quiz_id")
    private QuizEntity quiz;

    @OneToOne(cascade = CascadeType.ALL)
    @JoinColumn(name = "task_id")
    private TaskEntity task;

    @Column(unique = true, nullable = false)
    private String code;

    private int capacity;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    private CompetitionStatus status;

    @Column(nullable = false)
    private LocalDate createdAt;

    private Integer currentQuestion;

    private Instant questionStartMoment;

    @Enumerated(EnumType.STRING)
    private CompetitionMode competitionMode;

    private Integer maxTeamSize;

    @Enumerated(EnumType.STRING)
    private CompetitionType type;

    private Boolean powerUps;

    private Boolean hiddenByHost;

    public String resolveName(){
        if(this.getType() == CompetitionType.FILE_TASK){
            return this.getTask().getTitle();
        }

        return this.getQuiz().getName();
    }
}
