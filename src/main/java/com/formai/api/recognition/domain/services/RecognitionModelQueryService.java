package com.formai.api.recognition.domain.services;

import com.formai.api.recognition.domain.model.aggregates.RecognitionModel;
import com.formai.api.recognition.domain.model.queries.GetRecognitionModelQuery;

import java.util.Optional;

/**
 * RecognitionModelQueryService for the recognition context.
 *
 * @author Gonzalo Quedena
 */
public interface RecognitionModelQueryService {
    Optional<RecognitionModel> handle(GetRecognitionModelQuery query);
}
