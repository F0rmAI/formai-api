package com.formai.api.recognition.domain.model.queries;

import com.formai.api.recognition.domain.model.valueobjects.ClientId;
import com.formai.api.recognition.domain.model.valueobjects.RecognitionAttemptId;

/**
 * GetRecognitionAttemptByIdQuery for the recognition context.
 *
 * @author Gonzalo Quedena
 */
public record GetRecognitionAttemptByIdQuery(RecognitionAttemptId attemptId, ClientId clientId) {}
