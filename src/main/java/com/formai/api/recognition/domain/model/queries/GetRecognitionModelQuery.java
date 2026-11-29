package com.formai.api.recognition.domain.model.queries;

import com.formai.api.recognition.domain.model.valueobjects.RecognitionModelId;

/**
 * GetRecognitionModelQuery for the recognition context.
 *
 * @author Gonzalo Quedena
 */
public record GetRecognitionModelQuery(RecognitionModelId modelId) {}
