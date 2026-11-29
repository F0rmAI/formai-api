package com.formai.api.planning.domain.model.valueobjects;

import com.formai.api.planning.domain.exceptions.InvalidAssignedLoadException;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.util.List;

import static com.formai.api.planning.PlanningTestData.DEADLIFT_ID;
import static com.formai.api.planning.PlanningTestData.SQUAT_ID;
import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class AssignedLoadTest {

    @Test
    void shouldResolveOnlyTheMatchingExerciseOfTheSession() {
        var loads = List.of(new AssignedLoad(1, SQUAT_ID, new BigDecimal("45.5")));
        assertThat(AssignedLoad.personalize(loads, 1, SQUAT_ID)).isEqualByComparingTo("45.5");
        assertThat(AssignedLoad.personalize(loads, 2, SQUAT_ID)).isNull();
        assertThat(AssignedLoad.personalize(loads, 1, DEADLIFT_ID)).isNull();
        assertThat(AssignedLoad.personalize(List.of(), 1, SQUAT_ID)).isNull();
    }

    @Test
    void shouldRequireANonnegativeLoadAndAcceptZero() {
        assertThatThrownBy(() -> new AssignedLoad(1, SQUAT_ID, null))
                .isInstanceOf(InvalidAssignedLoadException.class);
        assertThatThrownBy(() -> new AssignedLoad(1, SQUAT_ID, new BigDecimal("-0.5")))
                .isInstanceOf(InvalidAssignedLoadException.class);
        assertThat(new AssignedLoad(1, SQUAT_ID, BigDecimal.ZERO).targetLoadKg()).isZero();
    }

    @Test
    void shouldRequireTheSessionAndExercise() {
        assertThatThrownBy(() -> new AssignedLoad(0, SQUAT_ID, BigDecimal.TEN))
                .isInstanceOf(InvalidAssignedLoadException.class);
        assertThatThrownBy(() -> new AssignedLoad(1, null, BigDecimal.TEN))
                .isInstanceOf(InvalidAssignedLoadException.class);
    }

    @Test
    void shouldRejectANoteLongerThanTheLimit() {
        assertThatThrownBy(() -> new AssignmentNote("x".repeat(501))).isInstanceOf(InvalidAssignedLoadException.class);
        assertThat(new AssignmentNote("x".repeat(500)).value()).hasSize(500);
    }
}
