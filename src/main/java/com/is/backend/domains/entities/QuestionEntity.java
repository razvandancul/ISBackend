package com.is.backend.domains.entities;

import com.fasterxml.jackson.annotation.JsonProperty;
import jakarta.persistence.*;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.util.List;

@AllArgsConstructor
@NoArgsConstructor
@Entity
@Builder
@Data
//@Table(name="question")
public class QuestionEntity {

    @Id
    private String id;

    @JsonProperty("questionText")
    private String text;

    @OneToMany(cascade = CascadeType.ALL, orphanRemoval = true)
    @JoinColumn(name = "question_id")
    @OrderColumn(name = "variant_position")
    private List<VariantEntity> variants;
}
