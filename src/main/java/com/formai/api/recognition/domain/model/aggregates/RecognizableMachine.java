package com.formai.api.recognition.domain.model.aggregates;

import com.formai.api.recognition.domain.model.commands.SyncRecognizableMachineCommand;
import com.formai.api.recognition.domain.model.valueobjects.MachineId;

/**
 * RecognizableMachine for the recognition context.
 *
 * @author Gonzalo Quedena
 */
public class RecognizableMachine {
    private MachineId id;
    private String name;
    private String muscleGroup;
    private boolean available;
    private com.formai.api.recognition.domain.model.valueobjects.RecognitionStability stability =
            com.formai.api.recognition.domain.model.valueobjects.RecognitionStability.STABLE;

    public void markUnstable() {
        stability =
                com.formai.api.recognition.domain.model.valueobjects.RecognitionStability.UNSTABLE;
    }

    public com.formai.api.recognition.domain.model.valueobjects.RecognitionStability
            getStability() {
        return stability;
    }

    public void setStability(
            com.formai.api.recognition.domain.model.valueobjects.RecognitionStability value) {
        stability = value;
    }

    public RecognizableMachine() {}

    public static RecognizableMachine syncFrom(SyncRecognizableMachineCommand command) {
        var machine = new RecognizableMachine();
        machine.id = command.machineId();
        machine.update(command);
        return machine;
    }

    public void update(SyncRecognizableMachineCommand command) {
        name = command.name();
        muscleGroup = command.muscleGroup();
        available = command.available();
    }

    public MachineId getId() {
        return id;
    }

    public void setId(MachineId value) {
        this.id = value;
    }

    public String getName() {
        return name;
    }

    public void setName(String value) {
        this.name = value;
    }

    public String getMuscleGroup() {
        return muscleGroup;
    }

    public void setMuscleGroup(String value) {
        this.muscleGroup = value;
    }

    public boolean getAvailable() {
        return available;
    }

    public void setAvailable(boolean value) {
        this.available = value;
    }
}
