package com.formai.api.recognition.domain.services;

import com.formai.api.recognition.domain.model.aggregates.RecognizableMachine;
import com.formai.api.recognition.domain.model.queries.GetRecognizableMachinesQuery;

import java.util.List;

/**
 * RecognizableMachineQueryService for the recognition context.
 *
 * @author Gonzalo Quedena
 */
public interface RecognizableMachineQueryService {
    List<RecognizableMachine> handle(GetRecognizableMachinesQuery query);

    List<RecognizableMachine> findAllByIds(
            List<com.formai.api.recognition.domain.model.valueobjects.MachineId> ids);
}
