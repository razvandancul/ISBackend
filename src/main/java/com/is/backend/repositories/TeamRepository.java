package com.is.backend.repositories;

import com.is.backend.domains.entities.TeamEntity;
import org.springframework.data.repository.CrudRepository;

import java.util.List;
import java.util.Optional;

public interface TeamRepository extends CrudRepository<TeamEntity, Long> {

    boolean existsByCode(String code);

    boolean existsByCompetitionIdAndName(Long competitionId, String name);

    Optional<TeamEntity> findByCode(String code);

    List<TeamEntity> findAllByCompetitionIdOrderByIdAsc(Long competitionId);
}
