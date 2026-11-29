package com.formai.api.catalog.domain.model.valueobjects;

/**
 * ReferencePhoto for the catalog context.
 *
 * @author Gonzalo Quedena
 */
public record ReferencePhoto(String mediaReference) {
    public ReferencePhoto {
        if (mediaReference == null || mediaReference.isBlank())
            throw new IllegalArgumentException("Photo reference is required");
    }
}
