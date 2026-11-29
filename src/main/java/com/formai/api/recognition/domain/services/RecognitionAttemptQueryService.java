package com.formai.api.recognition.domain.services;

import com.formai.api.recognition.domain.model.aggregates.RecognitionAttempt;
import com.formai.api.recognition.domain.model.queries.GetRecognitionAttemptByIdQuery;

import java.util.List;
import java.util.Optional;

/**
 * RecognitionAttemptQueryService for the recognition context.
 *
 * @author Gonzalo Quedena
 */
public interface RecognitionAttemptQueryService {
    List<com.formai.api.recognition.domain.model.readmodels.MachineUsageReport> handle(
            com.formai.api.recognition.domain.model.queries.GetMachineUsageReportQuery query);

    com.formai.api.recognition.domain.model.readmodels.AccuracyBoard handle(
            com.formai.api.recognition.domain.model.queries.GetMachineAccuracyReportQuery query);

    Optional<RecognitionAttempt> handle(GetRecognitionAttemptByIdQuery query);
}
