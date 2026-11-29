package com.formai.api.planning.infrastructure.persistence.transform;

import com.formai.api.planning.domain.model.commands.AssignRoutineCommand;
import com.formai.api.planning.domain.model.commands.UpdateRoutineCommand;
import com.formai.api.planning.domain.model.valueobjects.ExerciseStatus;
import com.formai.api.planning.domain.model.valueobjects.RoutineId;
import com.formai.api.planning.domain.model.valueobjects.RoutineStatus;
import com.formai.api.planning.domain.model.valueobjects.TrainingDays;
import org.junit.jupiter.api.Test;
import org.mapstruct.factory.Mappers;

import java.util.UUID;

import static com.formai.api.planning.PlanningTestData.CLIENT_ID;
import static com.formai.api.planning.PlanningTestData.SQUAT_ID;
import static com.formai.api.planning.PlanningTestData.START_DATE;
import static com.formai.api.planning.PlanningTestData.TRAINER_HOLDER_ID;
import static com.formai.api.planning.PlanningTestData.emptyPlan;
import static com.formai.api.planning.PlanningTestData.routine;
import static com.formai.api.planning.PlanningTestData.squat;
import static com.formai.api.planning.PlanningTestData.twoSessions;
import static org.assertj.core.api.Assertions.assertThat;

class PlanningJpaMappersTest {

    private final ExerciseJpaMapper exerciseMapper = Mappers.getMapper(ExerciseJpaMapper.class);
    private final RoutineJpaMapper routineMapper = Mappers.getMapper(RoutineJpaMapper.class);
    private final ClientPlanJpaMapper clientPlanMapper = Mappers.getMapper(ClientPlanJpaMapper.class);

    @Test
    void shouldRestoreAnExercise() {
        // Arrange
        var exercise = squat();
        exercise.archive();

        // Act
        var entity = exerciseMapper.toEntity(exercise);
        var restored = exerciseMapper.toDomain(entity);

        // Assert
        assertThat(entity.getStatus()).isEqualTo("ARCHIVED");
        assertThat(restored.getId()).isEqualTo(SQUAT_ID);
        assertThat(restored.getName()).isEqualTo(exercise.getName());
        assertThat(restored.getEquipment()).isEqualTo("Barbell");
        assertThat(restored.getStatus()).isEqualTo(ExerciseStatus.ARCHIVED);
    }

    @Test
    void shouldStoreEveryVersionAsJsonAndReadItBack() {
        var routine = routine();
        routine.revise(new UpdateRoutineCommand(routine.getId(), TRAINER_HOLDER_ID, routine.getName(),
                twoSessions().subList(0, 1)));
        routine.markActive();

        var entity = routineMapper.toEntity(routine);
        var restored = routineMapper.toDomain(entity);

        assertThat(entity.getVersions()).hasSize(2);
        assertThat(entity.getVersions().getFirst().getSessionsJson()).contains("Day A · Legs", SQUAT_ID.value().toString());
        assertThat(restored.getStatus()).isEqualTo(RoutineStatus.ACTIVE);
        assertThat(restored.getVersions()).hasSize(2);
        assertThat(restored.currentVersion().getNumber()).isEqualTo(2);
        assertThat(restored.currentVersion().getSessions()).hasSize(1);
        var squat = restored.getVersions().getFirst().getSessions().getFirst().getExercises().getFirst();
        assertThat(squat.getExerciseId()).isEqualTo(SQUAT_ID);
        assertThat(squat.getExerciseName()).isEqualTo("Squat");
        assertThat(squat.getPrescription()).isEqualTo(twoSessions().getFirst().getExercises().getFirst().getPrescription());
    }

    @Test
    void shouldKeepTheAssignmentHistory() {
        var plan = emptyPlan();
        plan.assign(new AssignRoutineCommand(new RoutineId(UUID.randomUUID()), CLIENT_ID, TRAINER_HOLDER_ID, START_DATE, TrainingDays.everyDay()));
        plan.assign(new AssignRoutineCommand(new RoutineId(UUID.randomUUID()), CLIENT_ID, TRAINER_HOLDER_ID,
                START_DATE.plusDays(30), TrainingDays.everyDay()));

        var restored = clientPlanMapper.toDomain(clientPlanMapper.toEntity(plan));

        assertThat(restored.getClientId()).isEqualTo(CLIENT_ID);
        assertThat(restored.getAssignments()).hasSize(2);
        assertThat(restored.getAssignments().getFirst().getPeriod().endDate()).isEqualTo(START_DATE.plusDays(29));
        assertThat(restored.currentAssignment()).hasValueSatisfying(current ->
                assertThat(current.getPeriod().startDate()).isEqualTo(START_DATE.plusDays(30)));
    }

    @Test
    void shouldStoreOnlyTemplateSetsRepsAndRest() {
        var json = routineMapper.toEntity(routine()).getVersions().getFirst().getSessionsJson();
        assertThat(json).doesNotContain("targetLoadKg").contains("restSeconds");
    }

    @Test
    void shouldRoundTripAssignedLoadsWithoutRestOverrides() {
        var routine = routine();
        var plan = emptyPlan();
        var load = new com.formai.api.planning.domain.model.valueobjects.AssignedLoad(1, SQUAT_ID,
                new java.math.BigDecimal("40.5"));
        plan.assign(new AssignRoutineCommand(routine.getId(), CLIENT_ID, TRAINER_HOLDER_ID, START_DATE,
                TrainingDays.everyDay(), java.util.Optional.empty(), java.util.List.of(load)));
        var entity = clientPlanMapper.toEntity(plan);
        assertThat(entity.getAssignments().getFirst().getLoadsJson()).contains("targetLoadKg", "40.5")
                .doesNotContain("restSeconds");
        var restored = clientPlanMapper.toDomain(entity).currentAssignment().orElseThrow();
        assertThat(restored.getLoads()).containsExactly(load);
        plan.personalizeCurrentAssignment(new com.formai.api.planning.domain.model.commands.PersonalizeAssignmentCommand(
                CLIENT_ID, TRAINER_HOLDER_ID, java.util.Optional.empty(), java.util.List.of()), routine.currentVersion());
        assertThat(clientPlanMapper.toDomain(clientPlanMapper.toEntity(plan)).currentAssignment().orElseThrow().getLoads())
                .isEmpty();
    }

}
