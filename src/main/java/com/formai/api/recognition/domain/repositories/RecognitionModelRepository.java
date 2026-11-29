package com.formai.api.recognition.domain.repositories;

import com.formai.api.recognition.domain.model.aggregates.RecognitionModel;
import com.formai.api.recognition.domain.model.valueobjects.RecognitionModelId;

import java.util.Optional;

/**
 * RecognitionModelRepository for the recognition context.
 *
 * @author Gonzalo Quedena
 */
public interface RecognitionModelRepository {
    RecognitionModel save(RecognitionModel model);

    Optional<RecognitionModel> findById(RecognitionModelId id);

    Optional<RecognitionModel> findForUpdate(RecognitionModelId id);
}
