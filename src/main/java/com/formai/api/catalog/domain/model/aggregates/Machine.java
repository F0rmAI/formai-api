package com.formai.api.catalog.domain.model.aggregates;

import com.formai.api.catalog.domain.exceptions.IncompleteUsageGuideException;
import com.formai.api.catalog.domain.exceptions.InvalidMachineStateException;
import com.formai.api.catalog.domain.model.commands.PublishMachineCommand;
import com.formai.api.catalog.domain.model.commands.RegisterMachineCommand;
import com.formai.api.catalog.domain.model.commands.UpdateUsageGuideCommand;
import com.formai.api.catalog.domain.model.entities.UsageGuide;
import com.formai.api.catalog.domain.model.valueobjects.MachineId;
import com.formai.api.catalog.domain.model.valueobjects.MachineName;
import com.formai.api.catalog.domain.model.valueobjects.MachineStatus;
import com.formai.api.catalog.domain.model.valueobjects.MuscleGroup;
import com.formai.api.catalog.domain.model.valueobjects.ReferencePhoto;
import com.formai.api.catalog.domain.model.valueobjects.ReviewDecision;

import java.time.Instant;
import java.util.List;
import java.util.Objects;
import java.util.UUID;

/**
 * Machine for the catalog context.
 *
 * @author Gonzalo Quedena
 */
public class Machine {
    private MachineId id;
    private MachineName name;
    private MuscleGroup muscleGroup;
    private MachineStatus status;
    private List<ReferencePhoto> referencePhotos;
    private UsageGuide usageGuide;
    private com.formai.api.catalog.domain.model.entities.GuideDraft draft;
    private Instant retiredAt;

    public Machine() {}

    public static Machine register(RegisterMachineCommand command) {
        var machine = new Machine();
        machine.id = new MachineId(UUID.randomUUID());
        machine.name = Objects.requireNonNull(command.name());
        machine.muscleGroup = Objects.requireNonNull(command.muscleGroup());
        machine.referencePhotos = List.copyOf(command.referencePhotos());
        if (machine.referencePhotos.isEmpty())
            throw new IllegalArgumentException("Reference photos are required");
        machine.usageGuide =
                new UsageGuide(
                        Objects.requireNonNull(command.animation()),
                        command.keySteps(),
                        command.commonMistakes());
        machine.status = MachineStatus.IN_REVIEW;
        return machine;
    }

    public void updateGuide(UpdateUsageGuideCommand command) {
        if (status == MachineStatus.RETIRED) throw new InvalidMachineStateException();
        usageGuide =
                new UsageGuide(
                        command.animation().orElse(usageGuide.getAnimation()),
                        command.keySteps(),
                        command.commonMistakes());
        // Every edit requires a fresh review before clients can see the guide again.
        status = MachineStatus.IN_REVIEW;
    }

    public void publish(PublishMachineCommand command) {
        if (status != MachineStatus.IN_REVIEW) throw new InvalidMachineStateException();
        if (!usageGuide.isComplete() || referencePhotos.size() < 8)
            throw new IncompleteUsageGuideException();
        usageGuide.setReview(new ReviewDecision(command.reviewerHolderId(), Instant.now()));
        status = MachineStatus.PUBLISHED;
        discardDraft();
    }

    public void retire() {
        if (status != MachineStatus.PUBLISHED) throw new InvalidMachineStateException();
        status = MachineStatus.RETIRED;
        retiredAt = Instant.now();
    }

    public void attachGuideDraft(com.formai.api.catalog.domain.model.entities.GuideDraft draft) {
        if (status != MachineStatus.IN_REVIEW) throw new InvalidMachineStateException();
        this.draft = Objects.requireNonNull(draft);
    }

    public void discardDraft() {

        draft = null;
    }

    public com.formai.api.catalog.domain.model.entities.GuideDraft getDraft() {
        return draft;
    }

    public void setDraft(com.formai.api.catalog.domain.model.entities.GuideDraft draft) {
        this.draft = draft;
    }

    public Instant getRetiredAt() {
        return retiredAt;
    }

    public void setRetiredAt(Instant retiredAt) {
        this.retiredAt = retiredAt;
    }

    public boolean isPublished() {
        return status == MachineStatus.PUBLISHED && usageGuide.isReviewed();
    }

    public MachineId getId() {
        return id;
    }

    public void setId(MachineId value) {
        this.id = value;
    }

    public MachineName getName() {
        return name;
    }

    public void setName(MachineName value) {
        this.name = value;
    }

    public MuscleGroup getMuscleGroup() {
        return muscleGroup;
    }

    public void setMuscleGroup(MuscleGroup value) {
        this.muscleGroup = value;
    }

    public MachineStatus getStatus() {
        return status;
    }

    public void setStatus(MachineStatus value) {
        this.status = value;
    }

    public List<ReferencePhoto> getReferencePhotos() {
        return referencePhotos;
    }

    public void setReferencePhotos(List<ReferencePhoto> value) {
        this.referencePhotos = value;
    }

    public UsageGuide getUsageGuide() {
        return usageGuide;
    }

    public void setUsageGuide(UsageGuide value) {
        this.usageGuide = value;
    }
}
