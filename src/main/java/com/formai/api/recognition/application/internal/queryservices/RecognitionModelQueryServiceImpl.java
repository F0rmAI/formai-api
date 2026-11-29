package com.formai.api.recognition.application.internal.queryservices;

import com.formai.api.recognition.domain.model.aggregates.RecognitionModel;
import com.formai.api.recognition.domain.model.queries.GetRecognitionModelQuery;
import com.formai.api.recognition.domain.repositories.RecognitionModelRepository;
import com.formai.api.recognition.domain.services.RecognitionModelQueryService;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.Optional;

/**
 * RecognitionModelQueryServiceImpl for the recognition context.
 *
 * @author Gonzalo Quedena
 */
@Service
@Transactional(readOnly = true)
public class RecognitionModelQueryServiceImpl implements RecognitionModelQueryService {
    private final RecognitionModelRepository repository;

    public RecognitionModelQueryServiceImpl(RecognitionModelRepository repository) {
        this.repository = repository;
    }

    public Optional<RecognitionModel> handle(GetRecognitionModelQuery query) {
        return repository.findById(query.modelId());
    }
}
