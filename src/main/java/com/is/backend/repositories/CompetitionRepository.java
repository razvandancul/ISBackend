package com.is.backend.repositories;

import com.is.backend.domains.entities.CompetitionEntity;
import com.is.backend.domains.entities.CompetitionStatus;
import jakarta.persistence.LockModeType;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.repository.CrudRepository;

import java.util.List;
import java.util.Optional;

public interface CompetitionRepository extends CrudRepository<CompetitionEntity, Long> {
    boolean existsByCode(String code);

    Optional<CompetitionEntity> findByCode(String code);

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    Optional<CompetitionEntity> findForUpdateByCode(String code);

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    Optional<CompetitionEntity> findForUpdateById(Long id);

    List<CompetitionEntity> findByHostId(Long hostId);

    List<CompetitionEntity> findByHostIdOrderByIdDesc(Long hostId);

    long countByStatus(CompetitionStatus status);

    boolean existsByQuizId(Long quizId);

    boolean existsByQuizIdAndStatusIn(
            Long quizId,
            List<CompetitionStatus> statuses
    );
}
