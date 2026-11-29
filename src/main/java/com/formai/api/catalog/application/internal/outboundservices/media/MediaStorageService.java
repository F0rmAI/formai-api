package com.formai.api.catalog.application.internal.outboundservices.media;

/**
 * MediaStorageService for the catalog context.
 *
 * @author Gonzalo Quedena
 */
public interface MediaStorageService {
    String store(byte[] content, String contentType);

    String publicUrl(String mediaReference);

    void delete(String mediaReference);
}
