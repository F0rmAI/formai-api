package com.formai.api.planning.interfaces.acl;

import com.formai.api.shared.contracts.planning.ActiveRoutineSnapshot;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

public interface PlanningContextFacade {
    // Internal projection enrichment only: callers must authorize the containing routine/session
    // first.
    List<com.formai.api.shared.contracts.planning.ExerciseMachineLink> fetchExerciseMachineLinks(
            List<UUID> ids);

    Optional<ActiveRoutineSnapshot> fetchActiveRoutine(UUID clientId);
}
