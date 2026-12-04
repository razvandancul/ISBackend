package com.is.backend.domains.entities;

import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@AllArgsConstructor
@NoArgsConstructor
@Entity
@Builder
//@Table(name="variant")
public class VariantEntity {

    @Id
    private String id;
    private String text;
    private Boolean correct;
}
