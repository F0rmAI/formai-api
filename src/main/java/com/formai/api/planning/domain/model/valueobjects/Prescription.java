package com.formai.api.planning.domain.model.valueobjects;

import com.formai.api.planning.domain.exceptions.InvalidRoutineException;

public record Prescription(int sets, int reps, int restSeconds) {

    public Prescription {
        if (sets <= 0 || reps <= 0) {
            throw new InvalidRoutineException("Sets and repetitions must be greater than zero");
        }
        if (restSeconds < 0) {
            throw new InvalidRoutineException("Rest must be zero or more");
        }
    }
}
