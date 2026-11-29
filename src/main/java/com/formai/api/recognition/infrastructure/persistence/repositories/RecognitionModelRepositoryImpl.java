package com.formai.api.recognition.infrastructure.persistence.repositories;

import com.formai.api.recognition.domain.model.aggregates.RecognitionModel;
import com.formai.api.recognition.domain.model.valueobjects.RecognitionModelId;
import com.formai.api.recognition.domain.repositories.RecognitionModelRepository;
import com.formai.api.recognition.infrastructure.persistence.transform.RecognitionModelJpaMapper;

import org.springframework.stereotype.Repository;
import org.springframework.transaction.annotation.Transactional;

import java.util.Optional;

/**
 * RecognitionModelRepositoryImpl for the recognition context.
 *
 * @author Gonzalo Quedena
 */
@Repository
@Transactional(readOnly = true)
public class RecognitionModelRepositoryImpl implements RecognitionModelRepository {
    private final RecognitionModelJpaRepository jpaRepository;
    private final RecognitionModelJpaMapper mapper;

    public RecognitionModelRepositoryImpl(
            RecognitionModelJpaRepository jpaRepository, RecognitionModelJpaMapper mapper) {
        this.jpaRepository = jpaRepository;
        this.mapper = mapper;
    }

    @Transactional
    public RecognitionModel save(RecognitionModel aggregate) {
        return mapper.toDomain(jpaRepository.save(mapper.toEntity(aggregate)));
    }

    @Transactional
    public Optional<RecognitionModel> findForUpdate(RecognitionModelId id) {
        return jpaRepository.findForUpdate(id.value()).map(mapper::toDomain);
    }

    public Optional<RecognitionModel> findById(RecognitionModelId id) {
        return jpaRepository.findById(id.value()).map(mapper::toDomain);
    }
}
