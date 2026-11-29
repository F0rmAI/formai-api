package com.formai.api.recognition.infrastructure.persistence.repositories;

import com.formai.api.recognition.infrastructure.persistence.entities.RecognitionAttemptJpaEntity;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.time.Instant;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

/**
 * RecognitionAttemptJpaRepository for the recognition context.
 *
 * @author Gonzalo Quedena
 */
public interface RecognitionAttemptJpaRepository
        extends JpaRepository<RecognitionAttemptJpaEntity, UUID> {
    @Query(
            value =
                    """
                    SELECT COALESCE(p.machine_id, a.chosen_machine_id) AS "machineId",
                           COUNT(*) AS recognitions,
                           COUNT(*) FILTER (WHERE a.feedback_correct = true) AS "confirmedHits",
                           COUNT(*) FILTER (WHERE a.feedback_correct = false) AS corrections
                    FROM recognition.recognition_attempts a
                    LEFT JOIN recognition.attempt_predictions p ON p.attempt_id = a.id AND p.position = 0
                    WHERE a.attempted_at >= :start AND a.attempted_at < :end
                      AND COALESCE(p.machine_id, a.chosen_machine_id) IS NOT NULL
                    GROUP BY COALESCE(p.machine_id, a.chosen_machine_id)
                    """,
            nativeQuery = true)
    List<RecognitionTallyProjection> tallyAll(
            @Param("start") Instant start, @Param("end") Instant end);

    @Query(
            value =
                    """
                    SELECT COALESCE(a.chosen_machine_id, p.machine_id) AS "machineId",
                           COUNT(*) AS recognitions,
                           COUNT(*) FILTER (WHERE a.feedback_correct = true) AS "confirmedHits",
                           COUNT(*) FILTER (WHERE a.feedback_correct = false) AS corrections
                    FROM recognition.recognition_attempts a
                    LEFT JOIN recognition.attempt_predictions p ON p.attempt_id = a.id AND p.position = 0
                    WHERE a.client_id IN (:clients) AND a.attempted_at >= :start AND a.attempted_at < :end
                      AND COALESCE(a.chosen_machine_id, p.machine_id) IS NOT NULL
                    GROUP BY COALESCE(a.chosen_machine_id, p.machine_id)
                    """,
            nativeQuery = true)
    List<RecognitionTallyProjection> tallyForClients(
            @Param("clients") List<UUID> clients,
            @Param("start") Instant start,
            @Param("end") Instant end);

    Optional<RecognitionAttemptJpaEntity> findByIdAndClientId(UUID id, UUID clientId);
}
