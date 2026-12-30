package com.is.backend.repositories;

import com.is.backend.domains.entities.SubmissionEntity;
import org.springframework.data.repository.CrudRepository;

import java.util.List;
import java.util.Optional;

public interface SubmissionRepository extends CrudRepository<SubmissionEntity, Long> {

    Optional<SubmissionEntity> findBySenderId(Long participantId);

    Optional<SubmissionEntity> findByTeamId(Long teamId);

    List<SubmissionEntity> findAllByCompetitionIdOrderByIdAsc(Long competitionId);

    boolean existsByCompetitionIdAndPointsIsNull(Long competitionId);
}
