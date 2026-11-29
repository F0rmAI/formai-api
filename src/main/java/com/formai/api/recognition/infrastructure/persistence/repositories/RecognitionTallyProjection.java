package com.formai.api.recognition.infrastructure.persistence.repositories;

import java.util.UUID;

public interface RecognitionTallyProjection {
    UUID getMachineId();

    long getRecognitions();

    long getConfirmedHits();

    long getCorrections();
}
