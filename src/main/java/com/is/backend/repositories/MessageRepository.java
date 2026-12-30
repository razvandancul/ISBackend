package com.is.backend.repositories;

import com.is.backend.domains.entities.MessageEntity;
import org.springframework.data.repository.CrudRepository;

import java.util.List;

public interface MessageRepository extends CrudRepository<MessageEntity, Long> {

    // The messages newer than the last one the client has.
    List<MessageEntity> findAllByTeamIdAndIdGreaterThanOrderByIdAsc(Long teamId, Long after);

    List<MessageEntity> findTop50ByTeamIdOrderByIdDesc(Long teamId);

    List<MessageEntity> findAllByTeamId(Long teamId);

    List<MessageEntity> findAllByTeamCompetitionId(Long competitionId);
}
