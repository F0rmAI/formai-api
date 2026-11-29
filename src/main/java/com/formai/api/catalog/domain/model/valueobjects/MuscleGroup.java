package com.formai.api.catalog.domain.model.valueobjects;

/**
 * MuscleGroup for the catalog context.
 *
 * @author Gonzalo Quedena
 */
public record MuscleGroup(String value) {
    public MuscleGroup {
        if (value == null || value.isBlank() || value.strip().length() > 60)
            throw new IllegalArgumentException("Invalid MuscleGroup");
        value = value.strip();
    }
}
