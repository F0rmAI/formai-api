package com.formai.api.planning.domain.model.valueobjects;

import com.formai.api.planning.domain.exceptions.InvalidAssignedLoadException;

import java.math.BigDecimal;
import java.util.List;

// The client's load for one exercise in one session. Omission means free load; zero is valid.
public record AssignedLoad(int sessionOrder, ExerciseId exerciseId, BigDecimal targetLoadKg) {

    public AssignedLoad {
        if (sessionOrder < 1 || exerciseId == null) {
            throw new InvalidAssignedLoadException("An assigned load needs a session and an exercise");
        }
        if (targetLoadKg == null || targetLoadKg.signum() < 0) {
            throw new InvalidAssignedLoadException("An assigned load is required and must be zero or more");
        }
    }

    public boolean appliesTo(int order, ExerciseId exercise) {
        return sessionOrder == order && exerciseId.equals(exercise);
    }

    // Loads survive version changes. Orphans are ignored because only prescribed pairs are resolved.
    public static BigDecimal personalize(List<AssignedLoad> loads, int sessionOrder, ExerciseId exerciseId) {
        return loads.stream()
                .filter(load -> load.appliesTo(sessionOrder, exerciseId))
                .findFirst()
                .map(AssignedLoad::targetLoadKg)
                .orElse(null);
    }
}
