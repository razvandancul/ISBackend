package com.is.backend.repositories;

import com.is.backend.domains.entities.QuestionEntity;
import org.springframework.data.repository.CrudRepository;

public interface QuestionRepository extends CrudRepository<QuestionEntity, String> {
}
