package com.formai.api.catalog.domain.exceptions;

public class GuideDraftGenerationUnavailableException extends RuntimeException {
    public GuideDraftGenerationUnavailableException() {
        super("La generación de borradores no está disponible. Ingresa la guía manualmente.");
    }
}
