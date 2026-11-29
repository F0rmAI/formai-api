package com.formai.api.catalog.infrastructure.persistence.repositories;

import com.formai.api.catalog.infrastructure.persistence.entities.MachineJpaEntity;

import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.UUID;

/**
 * MachineJpaRepository for the catalog context.
 *
 * @author Gonzalo Quedena
 */
public interface MachineJpaRepository extends JpaRepository<MachineJpaEntity, UUID> {
    boolean existsByNameIgnoreCase(String name);

    List<MachineJpaEntity> findAllByOrderByNameAsc();

    List<MachineJpaEntity> findAllByStatusOrderByNameAsc(String status);
}
