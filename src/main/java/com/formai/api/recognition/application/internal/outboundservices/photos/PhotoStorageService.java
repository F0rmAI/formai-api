package com.formai.api.recognition.application.internal.outboundservices.photos;

/**
 * PhotoStorageService for the recognition context.
 *
 * @author Gonzalo Quedena
 */
public interface PhotoStorageService {
    String store(byte[] photo);

    void delete(String mediaReference);

    byte[] read(String mediaReference);
}
