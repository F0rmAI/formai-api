package com.formai.api.recognition.interfaces.rest.transform;

import com.formai.api.recognition.domain.model.aggregates.RecognizableMachine;
import com.formai.api.recognition.interfaces.rest.resources.RecognizableMachineResource;

import org.springframework.stereotype.Component;

/**
 * RecognizableMachineAssembler for the recognition context.
 *
 * @author Gonzalo Quedena
 */
@Component
public class RecognizableMachineAssembler {
    public RecognizableMachineResource toResource(RecognizableMachine machine) {
        return new RecognizableMachineResource(
                machine.getId().value(),
                machine.getName(),
                machine.getMuscleGroup(),
                machine.getStability().name());
    }
}
