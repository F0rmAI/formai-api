package com.formai.api.recognition.infrastructure.persistence.repositories;

import com.formai.api.recognition.infrastructure.persistence.entities.RecognizableMachineJpaEntity;

import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.UUID;

/**
 * RecognizableMachineJpaRepository for the recognition context.
 *
 * @author Gonzalo Quedena
 */
public interface RecognizableMachineJpaRepository
        extends JpaRepository<RecognizableMachineJpaEntity, UUID> {
    List<RecognizableMachineJpaEntity> findAllByAvailableTrueOrderByNameAsc();
}
