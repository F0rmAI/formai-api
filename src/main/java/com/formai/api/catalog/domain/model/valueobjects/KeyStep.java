package com.formai.api.catalog.domain.model.valueobjects;

/**
 * KeyStep for the catalog context.
 *
 * @author Gonzalo Quedena
 */
public record KeyStep(String text, boolean requiresSupervision) {
    public KeyStep {
        if (text == null || text.isBlank() || text.length() > 1000)
            throw new IllegalArgumentException("Invalid key step");
        text = text.strip();
    }
}
