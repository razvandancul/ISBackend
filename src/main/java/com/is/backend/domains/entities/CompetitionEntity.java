package com.is.backend.domains.entities;


import com.is.backend.domains.dto.UserDTO;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

@Entity
@NoArgsConstructor
@AllArgsConstructor
@Data
public class CompetitionEntity {
    @Id
    private Long id;

    private UserDTO host;
    //TODO: start work on competition startup
}
