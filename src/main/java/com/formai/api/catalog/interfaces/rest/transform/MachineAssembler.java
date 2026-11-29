package com.formai.api.catalog.interfaces.rest.transform;

import com.formai.api.catalog.application.internal.outboundservices.media.MediaStorageService;
import com.formai.api.catalog.domain.model.aggregates.Machine;
import com.formai.api.catalog.domain.model.commands.RegisterMachineCommand;
import com.formai.api.catalog.domain.model.commands.UpdateUsageGuideCommand;
import com.formai.api.catalog.domain.model.entities.UsageGuide;
import com.formai.api.catalog.domain.model.valueobjects.CommonMistake;
import com.formai.api.catalog.domain.model.valueobjects.GuideAnimation;
import com.formai.api.catalog.domain.model.valueobjects.KeyStep;
import com.formai.api.catalog.domain.model.valueobjects.MachineId;
import com.formai.api.catalog.domain.model.valueobjects.MachineName;
import com.formai.api.catalog.domain.model.valueobjects.MuscleGroup;
import com.formai.api.catalog.domain.model.valueobjects.ReferencePhoto;
import com.formai.api.catalog.interfaces.rest.resources.KeyStepResource;
import com.formai.api.catalog.interfaces.rest.resources.MachineResource;
import com.formai.api.catalog.interfaces.rest.resources.RegisterMachineResource;
import com.formai.api.catalog.interfaces.rest.resources.UpdateUsageGuideResource;
import com.formai.api.catalog.interfaces.rest.resources.UsageGuideResource;

import org.springframework.stereotype.Component;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

/**
 * MachineAssembler for the catalog context.
 *
 * @author Gonzalo Quedena
 */
@Component
public class MachineAssembler {
    private final MediaStorageService media;

    public MachineAssembler(MediaStorageService media) {
        this.media = media;
    }

    public RegisterMachineCommand toCommand(
            RegisterMachineResource resource,
            List<ReferencePhoto> photos,
            GuideAnimation animation) {
        return new RegisterMachineCommand(
                new MachineName(resource.name()),
                new MuscleGroup(resource.muscleGroup()),
                photos,
                animation,
                resource.keySteps().stream()
                        .map(s -> new KeyStep(s.text(), s.requiresSupervision()))
                        .toList(),
                resource.commonMistakes().stream().map(CommonMistake::new).toList());
    }

    public UpdateUsageGuideCommand toCommand(UUID id, UpdateUsageGuideResource resource) {
        return new UpdateUsageGuideCommand(
                new MachineId(id),
                Optional.empty(),
                resource.keySteps().stream()
                        .map(s -> new KeyStep(s.text(), s.requiresSupervision()))
                        .toList(),
                resource.commonMistakes().stream().map(CommonMistake::new).toList());
    }

    public MachineResource toResource(Machine machine) {
        return new MachineResource(
                machine.getId().value(),
                machine.getName().value(),
                machine.getMuscleGroup().value(),
                machine.getStatus().name(),
                machine.getReferencePhotos().stream()
                        .map(p -> media.publicUrl(p.mediaReference()))
                        .toList(),
                toResource(machine.getId().value(), machine.getUsageGuide()),
                toResource(machine.getDraft()),
                machine.getRetiredAt());
    }

    public com.formai.api.catalog.interfaces.rest.resources.GuideDraftResource toResource(
            com.formai.api.catalog.domain.model.entities.GuideDraft draft) {
        return draft == null
                ? null
                : new com.formai.api.catalog.interfaces.rest.resources.GuideDraftResource(
                        draft.suggestedSteps(), draft.suggestedMistakes(), draft.generatedAt());
    }

    public UsageGuideResource toResource(UUID id, UsageGuide guide) {
        return new UsageGuideResource(
                id,
                media.publicUrl(guide.getAnimation().mediaReference()),
                guide.getAnimation().seconds(),
                guide.getKeySteps().stream()
                        .map(s -> new KeyStepResource(s.text(), s.requiresSupervision()))
                        .toList(),
                guide.getCommonMistakes().stream().map(CommonMistake::text).toList(),
                guide.isReviewed(),
                guide.getReview() == null ? null : guide.getReview().decidedAt());
    }
}
