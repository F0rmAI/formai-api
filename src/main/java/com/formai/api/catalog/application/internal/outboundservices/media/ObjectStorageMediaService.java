package com.formai.api.catalog.application.internal.outboundservices.media;

import com.formai.api.shared.infrastructure.storage.LocalFileStorage;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;

import java.io.ByteArrayInputStream;
import java.io.IOException;
import java.nio.file.Path;

import javax.imageio.ImageIO;

/**
 * ObjectStorageMediaService for the catalog context.
 *
 * @author Gonzalo Quedena
 */
@Service
public class ObjectStorageMediaService implements MediaStorageService {
    private final LocalFileStorage storage;
    private final String publicBaseUrl;

    public ObjectStorageMediaService(
            @Value("${formai.files.root:var}") String root,
            @Value("${formai.media.public-base-url:/media}") String publicBaseUrl) {
        storage = new LocalFileStorage(Path.of(root).resolve("machine-media"));
        this.publicBaseUrl = publicBaseUrl.replaceAll("/+$", "");
    }

    public String store(byte[] content, String contentType) {
        if (content == null || content.length == 0)
            throw new IllegalArgumentException("Media is empty");
        String extension;
        if ("image/jpeg".equals(contentType)) {
            if (content.length > 10 * 1024 * 1024
                    || content.length < 3
                    || (content[0] & 255) != 255
                    || (content[1] & 255) != 216)
                throw new IllegalArgumentException("Invalid JPEG or photo larger than 10 MB");
            try {
                if (ImageIO.read(new ByteArrayInputStream(content)) == null)
                    throw new IllegalArgumentException("Invalid JPEG");
            } catch (IOException ex) {
                throw new IllegalArgumentException("Invalid JPEG");
            }
            extension = "jpg";
        } else if ("video/mp4".equals(contentType)) {
            if (content.length > 20 * 1024 * 1024
                    || content.length < 12
                    || content[4] != 'f'
                    || content[5] != 't'
                    || content[6] != 'y'
                    || content[7] != 'p')
                throw new IllegalArgumentException("Invalid MP4 or animation larger than 20 MB");
            extension = "mp4";
        } else throw new IllegalArgumentException("Only image/jpeg and video/mp4 are allowed");
        // The configured root already isolates this module's public files.
        return storage.save(".", content, extension).substring(2);
    }

    public String publicUrl(String mediaReference) {
        storage.resolveSafely(mediaReference);
        if (mediaReference.contains("/") || mediaReference.contains("\\"))
            throw new IllegalArgumentException("Invalid media reference");
        return publicBaseUrl + "/" + mediaReference;
    }

    public void delete(String mediaReference) {
        storage.delete(mediaReference);
    }
}
