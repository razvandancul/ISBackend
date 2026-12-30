package com.is.backend.repositories;

import com.is.backend.domains.entities.VariantEntity;
import org.springframework.data.repository.CrudRepository;

public interface VariantRepository extends CrudRepository<VariantEntity, String> {
}
