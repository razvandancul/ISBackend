package com.is.backend.repositories;

import com.is.backend.domains.entities.QuizEntity;
import org.springframework.data.repository.CrudRepository;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;

@Repository
public interface QuizRepository extends CrudRepository<QuizEntity, Long> {
    List<QuizEntity> findByAuthorId(Long authorId);

    Optional<QuizEntity> findByIdAndAuthorId(Long id, Long authorId);
}
