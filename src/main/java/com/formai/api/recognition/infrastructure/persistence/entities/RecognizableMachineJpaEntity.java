package com.formai.api.recognition.infrastructure.persistence.entities;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;

import java.util.UUID;

/**
 * RecognizableMachineJpaEntity for the recognition context.
 *
 * @author Gonzalo Quedena
 */
@Entity
@Table(name = "recognizable_machines", schema = "recognition")
public class RecognizableMachineJpaEntity {
    @Id private UUID id;

    @Column(name = "name", nullable = false, length = 120)
    private String name;

    @Column(name = "muscle_group", nullable = false, length = 60)
    private String muscleGroup;

    @Column(name = "available", nullable = false)
    private boolean available;

    @Column(name = "stability", nullable = false, length = 20)
    private String stability = "STABLE";

    public String getStability() {
        return stability;
    }

    public void setStability(String value) {
        stability = value;
    }

    public RecognizableMachineJpaEntity() {}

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

    public boolean getAvailable() {
        return available;
    }

    public void setAvailable(boolean value) {
        this.available = value;
    }
}
