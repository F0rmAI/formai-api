package com.formai.api.catalog.infrastructure.persistence.entities;

import jakarta.persistence.*;

import java.time.Instant;
import java.util.UUID;

@Entity
@Table(name = "guide_views", schema = "catalog")
public class GuideViewJpaEntity {
    @Id private UUID id;

    @Column(name = "machine_id", nullable = false)
    private UUID machineId;

    @Column(name = "client_id", nullable = false)
    private UUID clientId;

    @Column(name = "viewed_at", nullable = false)
    private Instant viewedAt;

    public UUID getId() {
        return id;
    }

    public void setId(UUID value) {
        id = value;
    }

    public UUID getMachineId() {
        return machineId;
    }

    public void setMachineId(UUID value) {
        machineId = value;
    }

    public UUID getClientId() {
        return clientId;
    }

    public void setClientId(UUID value) {
        clientId = value;
    }

    public Instant getViewedAt() {
        return viewedAt;
    }

    public void setViewedAt(Instant value) {
        viewedAt = value;
    }
}
