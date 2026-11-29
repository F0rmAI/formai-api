package com.formai.api.catalog.infrastructure.persistence.entities;

import jakarta.persistence.Column;
import jakarta.persistence.Embeddable;

/**
 * KeyStepEmbeddable for the catalog context.
 *
 * @author Gonzalo Quedena
 */
@Embeddable
public class KeyStepEmbeddable {
    @Column(name = "position")
    private int position;

    @Column(name = "text", length = 1000)
    private String text;

    @Column(name = "requires_supervision")
    private boolean requiresSupervision;

    public KeyStepEmbeddable() {}

    public int getPosition() {
        return position;
    }

    public void setPosition(int value) {
        this.position = value;
    }

    public String getText() {
        return text;
    }

    public void setText(String value) {
        this.text = value;
    }

    public boolean getRequiresSupervision() {
        return requiresSupervision;
    }

    public void setRequiresSupervision(boolean value) {
        this.requiresSupervision = value;
    }
}
