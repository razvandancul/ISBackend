package com.is.backend.repositories;

import com.is.backend.domains.entities.PowerUpEntity;
import org.springframework.data.repository.CrudRepository;

import java.util.List;
import java.util.Optional;

public interface PowerUpRepository extends CrudRepository<PowerUpEntity, Long> {

    List<PowerUpEntity> findAllByParticipantIdOrderByIdAsc(Long participantId);

    Optional<PowerUpEntity> findByParticipantIdAndUsedQuestionId(Long participantId, String questionId);

    List<PowerUpEntity> findAllByParticipantCompetitionId(Long competitionId);
}
