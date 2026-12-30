package com.is.backend.repositories;

import com.is.backend.domains.entities.CompetitionParticipantEntity;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.repository.CrudRepository;

import java.util.List;
import java.util.Optional;

public interface CompetitionParticipantRepository extends CrudRepository<CompetitionParticipantEntity, Long> {

    boolean existsByCompetitionIdAndUserId(Long competitionId, Long userId);

    Optional<CompetitionParticipantEntity> findByCompetitionIdAndUserId(Long competitionId, Long userId);

    int countByCompetitionId(Long competitionId);

    @EntityGraph(attributePaths = "user")
    List<CompetitionParticipantEntity> findAllByCompetitionIdOrderByJoinedAtAscIdAsc(Long competitionId);

    @EntityGraph(attributePaths = "competition")
    List<CompetitionParticipantEntity> findTop10ByUserIdOrderByJoinedAtDescIdDesc(Long userId);

    int countByCompetitionIdAndTeamId(Long competitionId, Long teamId);

    boolean existsByCompetitionIdAndTeamIsNull(Long competitionId);
}
