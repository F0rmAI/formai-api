package com.formai.api.catalog.domain.model.valueobjects;

/**
 * GuideAnimation for the catalog context.
 *
 * @author Gonzalo Quedena
 */
public record GuideAnimation(String mediaReference, int seconds) {
    public GuideAnimation {
        if (mediaReference == null || mediaReference.isBlank() || seconds < 1)
            throw new IllegalArgumentException("Animation and positive duration are required");
    }
}
