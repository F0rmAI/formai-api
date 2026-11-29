package com.formai.api.recognition.infrastructure.persistence.repositories;

import com.formai.api.recognition.infrastructure.persistence.entities.RecognitionModelJpaEntity;

import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Optional;
import java.util.UUID;

/**
 * RecognitionModelJpaRepository for the recognition context.
 *
 * @author Gonzalo Quedena
 */
public interface RecognitionModelJpaRepository
        extends JpaRepository<RecognitionModelJpaEntity, UUID> {
    @org.springframework.data.jpa.repository.Lock(
            jakarta.persistence.LockModeType.PESSIMISTIC_WRITE)
    @org.springframework.data.jpa.repository.Query(
            "select m from RecognitionModelJpaEntity m where m.id = :id")
    Optional<RecognitionModelJpaEntity> findForUpdate(
            @org.springframework.data.repository.query.Param("id") UUID id);
}
