package com.is.backend.repositories;

import com.is.backend.domains.entities.ActivityEntity;
import com.is.backend.domains.entities.ActivityType;
import org.springframework.data.repository.CrudRepository;

import java.time.Instant;
import java.util.List;

public interface ActivityRepository extends CrudRepository<ActivityEntity, Long> {

    List<ActivityEntity> findAllByTypeAndMomentBetweenOrderByMomentAscIdAsc(
            ActivityType type, Instant from, Instant to);

    List<ActivityEntity> findAllByTypeAndUserEmailAndMomentBetweenOrderByMomentAscIdAsc(
            ActivityType type, String userEmail, Instant from, Instant to);
}
