package com.formai.api.catalog.domain.model.valueobjects;

/**
 * CommonMistake for the catalog context.
 *
 * @author Gonzalo Quedena
 */
public record CommonMistake(String text) {
    public CommonMistake {
        if (text == null || text.isBlank() || text.length() > 1000)
            throw new IllegalArgumentException("Invalid common mistake");
        text = text.strip();
    }
}
