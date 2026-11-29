package com.formai.api.catalog.infrastructure.persistence.transform;

import static com.formai.api.catalog.CatalogTestData.*;

import static org.assertj.core.api.Assertions.*;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;

import com.formai.api.catalog.domain.model.commands.UpdateUsageGuideCommand;
import com.formai.api.catalog.domain.model.valueobjects.CommonMistake;
import com.formai.api.catalog.domain.model.valueobjects.KeyStep;

import org.junit.jupiter.api.Test;
import org.mapstruct.factory.Mappers;

import java.util.List;
import java.util.Optional;

/**
 * MachineJpaMapperTest verifies the context contract.
 *
 * @author Gonzalo Quedena
 */
class MachineJpaMapperTest {
    @Test
    void preservesGuideCollectionsAndReviewAcrossPersistence() {
        var mapper = Mappers.getMapper(MachineJpaMapper.class);
        var original = published();
        var restored = mapper.toDomain(mapper.toEntity(original));
        assertThat(restored.isPublished()).isTrue();
        assertThat(restored.getUsageGuide().getReview())
                .isEqualTo(original.getUsageGuide().getReview());
        assertThat(restored.getUsageGuide().getKeySteps())
                .isEqualTo(original.getUsageGuide().getKeySteps());
        assertThat(restored.getReferencePhotos()).isEqualTo(original.getReferencePhotos());
    }

    @Test
    void preservesStepOrderAndSupervisionFlags() {
        var mapper = Mappers.getMapper(MachineJpaMapper.class);
        var machine = machine();
        machine.updateGuide(
                new UpdateUsageGuideCommand(
                        MACHINE_ID,
                        Optional.empty(),
                        List.of(new KeyStep("Primero", true), new KeyStep("Segundo", false)),
                        List.of(new CommonMistake("Error"))));
        var entity = mapper.toEntity(machine);
        assertThat(entity.getKeySteps()).extracting(s -> s.getPosition()).containsExactly(1, 2);
        var restored = mapper.toDomain(entity);
        assertThat(restored.getUsageGuide().getKeySteps())
                .containsExactly(new KeyStep("Primero", true), new KeyStep("Segundo", false));
    }
}
