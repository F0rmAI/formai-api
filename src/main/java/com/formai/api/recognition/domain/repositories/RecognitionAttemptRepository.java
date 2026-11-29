package com.formai.api.recognition.domain.repositories;

import com.formai.api.recognition.domain.model.aggregates.RecognitionAttempt;
import com.formai.api.recognition.domain.model.valueobjects.ClientId;
import com.formai.api.recognition.domain.model.valueobjects.RecognitionAttemptId;

import java.util.List;
import java.util.Optional;

/**
 * RecognitionAttemptRepository for the recognition context.
 *
 * @author Gonzalo Quedena
 */
public interface RecognitionAttemptRepository {
    List<com.formai.api.recognition.domain.model.readmodels.RecognitionTally> tallyByMachine(
            List<ClientId> clients,
            com.formai.api.recognition.domain.model.valueobjects.ReportPeriod period);

    List<com.formai.api.recognition.domain.model.readmodels.RecognitionTally> tallyAllByMachine(
            com.formai.api.recognition.domain.model.valueobjects.ReportPeriod period);

    RecognitionAttempt save(RecognitionAttempt attempt);

    Optional<RecognitionAttempt> findByIdAndClientId(RecognitionAttemptId id, ClientId clientId);
}
