package com.formai.api.recognition.domain.repositories;

import com.formai.api.recognition.domain.model.aggregates.RecognizableMachine;
import com.formai.api.recognition.domain.model.valueobjects.MachineId;

import java.util.List;
import java.util.Optional;

/**
 * RecognizableMachineRepository for the recognition context.
 *
 * @author Gonzalo Quedena
 */
public interface RecognizableMachineRepository {
    RecognizableMachine save(RecognizableMachine machine);

    Optional<RecognizableMachine> findById(MachineId id);

    List<RecognizableMachine> findAllAvailable();

    List<RecognizableMachine> findAllByIds(List<MachineId> ids);
}
