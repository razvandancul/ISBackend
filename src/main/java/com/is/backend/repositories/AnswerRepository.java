package com.is.backend.repositories;

import com.is.backend.domains.entities.AnswerEntity;
import org.springframework.data.repository.CrudRepository;

import java.util.List;

public interface AnswerRepository extends CrudRepository<AnswerEntity, Long> {

    boolean existsByParticipantIdAndQuestionId(Long participantId, String questionId);

    List<AnswerEntity> findAllByParticipantCompetitionId(Long competitionId);
}
