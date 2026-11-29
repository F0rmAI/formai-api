package com.formai.api.catalog.infrastructure.persistence.transform;

import com.formai.api.catalog.domain.model.aggregates.Machine;
import com.formai.api.catalog.domain.model.entities.UsageGuide;
import com.formai.api.catalog.domain.model.valueobjects.CommonMistake;
import com.formai.api.catalog.domain.model.valueobjects.GuideAnimation;
import com.formai.api.catalog.domain.model.valueobjects.KeyStep;
import com.formai.api.catalog.domain.model.valueobjects.MachineId;
import com.formai.api.catalog.domain.model.valueobjects.MachineName;
import com.formai.api.catalog.domain.model.valueobjects.MuscleGroup;
import com.formai.api.catalog.domain.model.valueobjects.ReferencePhoto;
import com.formai.api.catalog.domain.model.valueobjects.ReviewDecision;
import com.formai.api.catalog.infrastructure.persistence.entities.KeyStepEmbeddable;
import com.formai.api.catalog.infrastructure.persistence.entities.MachineJpaEntity;

import org.mapstruct.AfterMapping;
import org.mapstruct.Mapper;
import org.mapstruct.Mapping;
import org.mapstruct.MappingTarget;
import org.mapstruct.ReportingPolicy;

import java.util.UUID;

/**
 * MachineJpaMapper for the catalog context.
 *
 * @author Gonzalo Quedena
 */
@Mapper(componentModel = "spring", unmappedTargetPolicy = ReportingPolicy.ERROR)
public interface MachineJpaMapper {
    @Mapping(target = "animationReference", source = "usageGuide.animation.mediaReference")
    @Mapping(target = "animationSeconds", source = "usageGuide.animation.seconds")
    @Mapping(target = "keySteps", source = "usageGuide.keySteps")
    @Mapping(target = "commonMistakes", source = "usageGuide.commonMistakes")
    @Mapping(target = "reviewedBy", source = "usageGuide.review.reviewerHolderId")
    @Mapping(target = "reviewedAt", source = "usageGuide.review.decidedAt")
    @Mapping(target = "draftSteps", source = "draft.suggestedSteps")
    @Mapping(target = "draftMistakes", source = "draft.suggestedMistakes")
    @Mapping(target = "draftGeneratedAt", source = "draft.generatedAt")
    MachineJpaEntity toEntity(Machine domain);

    @Mapping(target = "usageGuide", expression = "java(guide(entity))")
    @Mapping(target = "draft", source = "entity", qualifiedByName = "guideDraft")
    Machine toDomain(MachineJpaEntity entity);

    default UUID map(MachineId value) {
        return value == null ? null : value.value();
    }

    default MachineId mapMachineId(UUID value) {
        return value == null ? null : new MachineId(value);
    }

    default String map(MachineName value) {
        return value == null ? null : value.value();
    }

    default MachineName mapMachineName(String value) {
        return value == null ? null : new MachineName(value);
    }

    default String map(MuscleGroup value) {
        return value == null ? null : value.value();
    }

    default MuscleGroup mapMuscleGroup(String value) {
        return value == null ? null : new MuscleGroup(value);
    }

    default String map(ReferencePhoto value) {
        return value.mediaReference();
    }

    default ReferencePhoto mapPhoto(String value) {
        return new ReferencePhoto(value);
    }

    default String map(CommonMistake value) {
        return value.text();
    }

    @Mapping(target = "position", ignore = true)
    KeyStepEmbeddable map(KeyStep step);

    @AfterMapping
    default void positionSteps(@MappingTarget MachineJpaEntity entity) {
        if (entity.getDraftSteps() == null) entity.setDraftSteps(new java.util.ArrayList<>());
        if (entity.getDraftMistakes() == null) entity.setDraftMistakes(new java.util.ArrayList<>());
        for (int index = 0; index < entity.getKeySteps().size(); index++) {
            entity.getKeySteps().get(index).setPosition(index + 1);
        }
    }

    @org.mapstruct.Named("guideDraft")
    default com.formai.api.catalog.domain.model.entities.GuideDraft guideDraft(
            MachineJpaEntity entity) {
        return entity.getDraftGeneratedAt() == null
                ? null
                : new com.formai.api.catalog.domain.model.entities.GuideDraft(
                        entity.getDraftSteps(),
                        entity.getDraftMistakes(),
                        entity.getDraftGeneratedAt());
    }

    default UsageGuide guide(MachineJpaEntity entity) {
        var guide =
                new UsageGuide(
                        new GuideAnimation(
                                entity.getAnimationReference(), entity.getAnimationSeconds()),
                        entity.getKeySteps().stream()
                                .map(s -> new KeyStep(s.getText(), s.getRequiresSupervision()))
                                .toList(),
                        entity.getCommonMistakes().stream().map(CommonMistake::new).toList());
        if (entity.getReviewedBy() != null)
            guide.setReview(new ReviewDecision(entity.getReviewedBy(), entity.getReviewedAt()));
        return guide;
    }
}
