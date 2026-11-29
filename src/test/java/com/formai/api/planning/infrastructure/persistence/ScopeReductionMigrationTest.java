package com.formai.api.planning.infrastructure.persistence;

import com.formai.api.planning.infrastructure.persistence.entities.AssignmentEmbeddable;
import com.formai.api.tracking.infrastructure.persistence.entities.PlannedExerciseEmbeddable;
import jakarta.persistence.Column;
import org.junit.jupiter.api.Test;
import org.springframework.core.io.ClassPathResource;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.List;
import java.util.regex.Pattern;

import static org.assertj.core.api.Assertions.assertThat;

class ScopeReductionMigrationTest {

    private static String sql(String location) throws IOException {
        return new ClassPathResource("db/migration/" + location).getContentAsString(StandardCharsets.UTF_8);
    }

    @Test
    void shouldSeedExactlyTheSevenContractExercisesWithFixedIdsAndEquipment() throws IOException {
        var migration = sql("planning/V6__assigned_loads_and_reduced_global_catalog.sql");
        var rows = new ArrayList<String>();
        var matcher = Pattern.compile("\\('([^']+)', NULL, '([^']+)', '([^']+)', '([^']+)', 'ACTIVE'\\)")
                .matcher(migration);
        while (matcher.find()) {
            rows.add(matcher.group(1) + "|" + matcher.group(2) + "|" + matcher.group(3) + "|" + matcher.group(4));
        }
        assertThat(rows).containsExactlyElementsOf(List.of(
                "a1b2c3d4-0000-4000-8000-000000000101|Press de pecho en máquina|Pecho|Máquina de press de pecho",
                "a1b2c3d4-0000-4000-8000-000000000103|Press de banca con barra|Pecho|Barra y banco plano",
                "a1b2c3d4-0000-4000-8000-000000000104|Jalón al pecho|Espalda|Polea alta",
                "a1b2c3d4-0000-4000-8000-000000000106|Remo con mancuerna a una mano|Espalda|Mancuerna y banco",
                "a1b2c3d4-0000-4000-8000-000000000107|Prensa de pierna 45°|Piernas|Máquina de prensa 45°",
                "a1b2c3d4-0000-4000-8000-000000000108|Extensión de cuádriceps|Piernas|Máquina de extensión",
                "a1b2c3d4-0000-4000-8000-000000000110|Elevación de talones sentado|Piernas|Máquina de pantorrilla"));
        assertThat(migration).contains("DELETE FROM planning.exercises WHERE holder_id IS NULL;")
                .doesNotContain("UPDATE ", "DO $$");
    }

    @Test
    void shouldAlignTheAssignmentJsonColumnWithJpaWithoutLegacyConversion() throws Exception {
        var column = AssignmentEmbeddable.class.getDeclaredField("loadsJson").getAnnotation(Column.class);
        assertThat(column.name()).isEqualTo("loads_json");
        assertThat(sql("planning/V6__assigned_loads_and_reduced_global_catalog.sql"))
                .contains("ALTER TABLE planning.client_plan_assignments RENAME COLUMN adjustments_json TO loads_json;");
    }

    @Test
    void shouldAllowFreeTargetLoadWithoutRelaxingRecordedLoad() throws Exception {
        var column = PlannedExerciseEmbeddable.class.getDeclaredField("targetLoadKg").getAnnotation(Column.class);
        assertThat(column.nullable()).isTrue();
        assertThat(sql("tracking/V5__allow_free_target_load.sql"))
                .contains("ALTER TABLE tracking.workout_session_exercises ALTER COLUMN target_load_kg DROP NOT NULL;")
                .doesNotContain("ALTER TABLE tracking.workout_session_sets");
    }
}
