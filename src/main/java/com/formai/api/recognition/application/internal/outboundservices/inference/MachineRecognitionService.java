package com.formai.api.recognition.application.internal.outboundservices.inference;

import com.formai.api.recognition.domain.model.valueobjects.Prediction;

import java.io.ByteArrayInputStream;
import java.io.IOException;
import java.util.List;

import javax.imageio.ImageIO;

/**
 * MachineRecognitionService for the recognition context.
 *
 * @author Gonzalo Quedena
 */
public interface MachineRecognitionService {
    List<Prediction> classify(byte[] photo);

    int activeModelVersion();

    default boolean isReadable(byte[] photo) {
        try {
            return photo != null && ImageIO.read(new ByteArrayInputStream(photo)) != null;
        } catch (IOException | RuntimeException ex) {
            return false;
        }
    }
}
