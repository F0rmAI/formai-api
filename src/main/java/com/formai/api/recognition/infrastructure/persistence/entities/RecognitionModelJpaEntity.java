package com.formai.api.recognition.infrastructure.persistence.entities;

import jakarta.persistence.CollectionTable;
import jakarta.persistence.Column;
import jakarta.persistence.ElementCollection;
import jakarta.persistence.Entity;
import jakarta.persistence.FetchType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.OrderColumn;
import jakarta.persistence.Table;

import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

/**
 * RecognitionModelJpaEntity for the recognition context.
 *
 * @author Gonzalo Quedena
 */
@Entity
@Table(name = "recognition_models", schema = "recognition")
public class RecognitionModelJpaEntity {
    @Id private UUID id;

    @Column(name = "threshold", nullable = false, precision = 10, scale = 9)
    private BigDecimal threshold;

    @ElementCollection(fetch = FetchType.EAGER)
    @CollectionTable(
            name = "model_versions",
            schema = "recognition",
            joinColumns = @JoinColumn(name = "model_id"))
    @OrderColumn(name = "position")
    private List<ModelVersionEmbeddable> versions = new ArrayList<>();

    public RecognitionModelJpaEntity() {}

    public UUID getId() {
        return id;
    }

    public void setId(UUID value) {
        this.id = value;
    }

    public BigDecimal getThreshold() {
        return threshold;
    }

    public void setThreshold(BigDecimal value) {
        this.threshold = value;
    }

    public List<ModelVersionEmbeddable> getVersions() {
        return versions;
    }

    public void setVersions(List<ModelVersionEmbeddable> value) {
        this.versions = value;
    }
}
