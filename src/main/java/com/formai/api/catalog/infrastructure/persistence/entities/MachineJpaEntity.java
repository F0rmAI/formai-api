package com.formai.api.catalog.infrastructure.persistence.entities;

import jakarta.persistence.CollectionTable;
import jakarta.persistence.Column;
import jakarta.persistence.ElementCollection;
import jakarta.persistence.Entity;
import jakarta.persistence.FetchType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.OrderColumn;
import jakarta.persistence.Table;

import java.time.Instant;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

/**
 * MachineJpaEntity for the catalog context.
 *
 * @author Gonzalo Quedena
 */
@Entity
@Table(name = "machines", schema = "catalog")
public class MachineJpaEntity {
    @Id private UUID id;

    @Column(name = "name", nullable = false, length = 120)
    private String name;

    @Column(name = "muscle_group", nullable = false, length = 60)
    private String muscleGroup;

    @Column(name = "status", nullable = false, length = 20)
    private String status;

    @ElementCollection(fetch = FetchType.EAGER)
    @CollectionTable(
            name = "machine_reference_photos",
            schema = "catalog",
            joinColumns = @JoinColumn(name = "machine_id"))
    @OrderColumn(name = "position")
    @Column(name = "media_reference")
    private List<String> referencePhotos = new ArrayList<>();

    @Column(name = "animation_reference")
    private String animationReference;

    @Column(name = "animation_seconds", nullable = false)
    private int animationSeconds;

    @ElementCollection(fetch = FetchType.EAGER)
    @CollectionTable(
            name = "machine_key_steps",
            schema = "catalog",
            joinColumns = @JoinColumn(name = "machine_id"))
    @OrderColumn(name = "step_order")
    private List<KeyStepEmbeddable> keySteps = new ArrayList<>();

    @ElementCollection(fetch = FetchType.EAGER)
    @CollectionTable(
            name = "machine_common_mistakes",
            schema = "catalog",
            joinColumns = @JoinColumn(name = "machine_id"))
    @OrderColumn(name = "position")
    @Column(name = "text", length = 1000)
    private List<String> commonMistakes = new ArrayList<>();

    @Column(name = "reviewed_by", length = 64)
    private String reviewedBy;

    @Column(name = "reviewed_at")
    private Instant reviewedAt;

    @Column(name = "retired_at")
    private Instant retiredAt;

    @Column(name = "draft_generated_at")
    private Instant draftGeneratedAt;

    @ElementCollection(fetch = FetchType.EAGER)
    @CollectionTable(
            name = "machine_draft_steps",
            schema = "catalog",
            joinColumns = @JoinColumn(name = "machine_id"))
    @OrderColumn(name = "position")
    @Column(name = "text", length = 1000)
    private List<String> draftSteps = new ArrayList<>();

    @ElementCollection(fetch = FetchType.EAGER)
    @CollectionTable(
            name = "machine_draft_mistakes",
            schema = "catalog",
            joinColumns = @JoinColumn(name = "machine_id"))
    @OrderColumn(name = "position")
    @Column(name = "text", length = 1000)
    private List<String> draftMistakes = new ArrayList<>();

    public Instant getRetiredAt() {
        return retiredAt;
    }

    public void setRetiredAt(Instant value) {
        retiredAt = value;
    }

    public Instant getDraftGeneratedAt() {
        return draftGeneratedAt;
    }

    public void setDraftGeneratedAt(Instant value) {
        draftGeneratedAt = value;
    }

    public List<String> getDraftSteps() {
        return draftSteps;
    }

    public void setDraftSteps(List<String> value) {
        draftSteps = value;
    }

    public List<String> getDraftMistakes() {
        return draftMistakes;
    }

    public void setDraftMistakes(List<String> value) {
        draftMistakes = value;
    }

    public MachineJpaEntity() {}

    public UUID getId() {
        return id;
    }

    public void setId(UUID value) {
        this.id = value;
    }

    public String getName() {
        return name;
    }

    public void setName(String value) {
        this.name = value;
    }

    public String getMuscleGroup() {
        return muscleGroup;
    }

    public void setMuscleGroup(String value) {
        this.muscleGroup = value;
    }

    public String getStatus() {
        return status;
    }

    public void setStatus(String value) {
        this.status = value;
    }

    public List<String> getReferencePhotos() {
        return referencePhotos;
    }

    public void setReferencePhotos(List<String> value) {
        this.referencePhotos = value;
    }

    public String getAnimationReference() {
        return animationReference;
    }

    public void setAnimationReference(String value) {
        this.animationReference = value;
    }

    public int getAnimationSeconds() {
        return animationSeconds;
    }

    public void setAnimationSeconds(int value) {
        this.animationSeconds = value;
    }

    public List<KeyStepEmbeddable> getKeySteps() {
        return keySteps;
    }

    public void setKeySteps(List<KeyStepEmbeddable> value) {
        this.keySteps = value;
    }

    public List<String> getCommonMistakes() {
        return commonMistakes;
    }

    public void setCommonMistakes(List<String> value) {
        this.commonMistakes = value;
    }

    public String getReviewedBy() {
        return reviewedBy;
    }

    public void setReviewedBy(String value) {
        this.reviewedBy = value;
    }

    public Instant getReviewedAt() {
        return reviewedAt;
    }

    public void setReviewedAt(Instant value) {
        this.reviewedAt = value;
    }
}
