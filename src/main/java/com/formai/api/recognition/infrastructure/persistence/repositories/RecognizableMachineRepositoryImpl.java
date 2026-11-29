package com.formai.api.recognition.infrastructure.persistence.repositories;

import com.formai.api.recognition.domain.model.aggregates.RecognizableMachine;
import com.formai.api.recognition.domain.model.valueobjects.MachineId;
import com.formai.api.recognition.domain.repositories.RecognizableMachineRepository;
import com.formai.api.recognition.infrastructure.persistence.transform.RecognizableMachineJpaMapper;

import org.springframework.stereotype.Repository;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.Optional;

/**
 * RecognizableMachineRepositoryImpl for the recognition context.
 *
 * @author Gonzalo Quedena
 */
@Repository
@Transactional(readOnly = true)
public class RecognizableMachineRepositoryImpl implements RecognizableMachineRepository {
    private final RecognizableMachineJpaRepository jpaRepository;
    private final RecognizableMachineJpaMapper mapper;

    public RecognizableMachineRepositoryImpl(
            RecognizableMachineJpaRepository jpaRepository, RecognizableMachineJpaMapper mapper) {
        this.jpaRepository = jpaRepository;
        this.mapper = mapper;
    }

    @Transactional
    public RecognizableMachine save(RecognizableMachine aggregate) {
        return mapper.toDomain(jpaRepository.save(mapper.toEntity(aggregate)));
    }

    public Optional<RecognizableMachine> findById(MachineId id) {
        return jpaRepository.findById(id.value()).map(mapper::toDomain);
    }

    public List<RecognizableMachine> findAllAvailable() {
        return jpaRepository.findAllByAvailableTrueOrderByNameAsc().stream()
                .map(mapper::toDomain)
                .toList();
    }

    public List<RecognizableMachine> findAllByIds(List<MachineId> ids) {
        return jpaRepository.findAllById(ids.stream().map(MachineId::value).toList()).stream()
                .map(mapper::toDomain)
                .toList();
    }
}
