package com.formai.api.planning.domain.model.aggregates;

import com.formai.api.planning.domain.exceptions.InvalidMuscleGroupException;
import com.formai.api.planning.domain.model.commands.CreateExerciseCommand;
import com.formai.api.planning.domain.model.commands.LinkExerciseToMachineCommand;
import com.formai.api.planning.domain.model.valueobjects.ExerciseName;
import com.formai.api.planning.domain.model.valueobjects.ExerciseOrigin;
import com.formai.api.planning.domain.model.valueobjects.ExerciseStatus;
import com.formai.api.planning.domain.model.valueobjects.MachineId;
import com.formai.api.planning.domain.model.valueobjects.MuscleGroup;
import org.junit.jupiter.api.Test;

import java.util.Optional;
import java.util.UUID;

import static com.formai.api.planning.PlanningTestData.SQUAT_ID;
import static com.formai.api.planning.PlanningTestData.TRAINER_HOLDER_ID;
import static com.formai.api.planning.PlanningTestData.squat;
import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class ExerciseTest {

    @Test
    void shouldCreateAnActiveExerciseOfTheTrainer() {
        // Act
        var exercise = squat();

        // Assert
        assertThat(exercise.getHolderId()).isEqualTo(TRAINER_HOLDER_ID);
        assertThat(exercise.getName().value()).isEqualTo("Squat");
        assertThat(exercise.getMuscleGroup().value()).isEqualTo("Piernas");
        assertThat(exercise.getEquipment()).isEqualTo("Barbell");
        assertThat(exercise.getStatus()).isEqualTo(ExerciseStatus.ACTIVE);
    }

    @Test
    void shouldLeaveEquipmentEmptyWhenNoneIsGiven() {
        var exercise = Exercise.create(new CreateExerciseCommand(TRAINER_HOLDER_ID, new ExerciseName(" Push-up "),
                new MuscleGroup("Pecho"), Optional.of("  ")));

        assertThat(exercise.getName().value()).isEqualTo("Push-up");
        assertThat(exercise.getEquipment()).isNull();
    }

    @Test
    void shouldArchiveAndRestore() {
        var exercise = squat();

        exercise.archive();
        assertThat(exercise.isActive()).isFalse();

        exercise.restore();
        exercise.restore();
        assertThat(exercise.getStatus()).isEqualTo(ExerciseStatus.ACTIVE);
    }

    @Test
    void shouldStartWithoutAMachine() {
        assertThat(squat().getMachineId()).isNull();
    }

    @Test
    void shouldLinkToAMachine() {
        var exercise = squat();
        var machineId = new MachineId(UUID.randomUUID());

        exercise.linkToMachine(new LinkExerciseToMachineCommand(SQUAT_ID, TRAINER_HOLDER_ID, machineId));

        assertThat(exercise.getMachineId()).isEqualTo(machineId);
    }

    @Test
    void shouldRejectAMuscleGroupThatIsNotStandard() {
        assertThatThrownBy(() -> Exercise.create(new CreateExerciseCommand(TRAINER_HOLDER_ID, new ExerciseName("Squat"),
                new MuscleGroup("Legs"), Optional.empty())))
                .isInstanceOf(InvalidMuscleGroupException.class);
    }

    @Test
    void shouldTellAnOwnExerciseFromAGlobalOne() {
        var own = squat();
        var global = squat();
        global.setHolderId(null);

        assertThat(own.origin()).isEqualTo(ExerciseOrigin.OWN);
        assertThat(global.isGlobal()).isTrue();
        assertThat(global.origin()).isEqualTo(ExerciseOrigin.GLOBAL);
    }

    @Test
    void shouldRejectFormerStandardGroupsButReadLegacyValues() {
        for (var group : java.util.List.of("Pectoral", "Cuádriceps", "Core", "Hombros", "Bíceps",
                "Tríceps", "Glúteos", "Isquiotibiales", "Pantorrillas", "Cuerpo completo")) {
            assertThat(new MuscleGroup(group).value()).isEqualTo(group);
            assertThatThrownBy(() -> Exercise.create(new CreateExerciseCommand(TRAINER_HOLDER_ID,
                    new ExerciseName("Legacy"), new MuscleGroup(group), Optional.empty())))
                    .isInstanceOf(InvalidMuscleGroupException.class);
        }
    }

}
