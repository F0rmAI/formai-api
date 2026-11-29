package com.formai.api.recognition.application.internal.outboundservices.photos;

import com.formai.api.shared.infrastructure.storage.LocalFileStorage;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;

import java.io.ByteArrayInputStream;
import java.io.IOException;
import java.nio.file.Path;

import javax.imageio.ImageIO;

/**
 * ObjectStoragePhotoService for the recognition context.
 *
 * @author Gonzalo Quedena
 */
@Service
public class ObjectStoragePhotoService implements PhotoStorageService {
    private final LocalFileStorage storage;

    public ObjectStoragePhotoService(@Value("${formai.files.root:var}") String root) {
        storage = new LocalFileStorage(Path.of(root).resolve("recognition-photos"));
    }

    public String store(byte[] photo) {
        if (photo == null
                || photo.length > 10 * 1024 * 1024
                || photo.length < 3
                || (photo[0] & 255) != 255
                || (photo[1] & 255) != 216)
            throw new IllegalArgumentException("Only JPEG photos up to 10 MB are allowed");
        try {
            if (ImageIO.read(new ByteArrayInputStream(photo)) == null)
                throw new IllegalArgumentException("Invalid JPEG");
        } catch (IOException ex) {
            throw new IllegalArgumentException("Invalid JPEG");
        }
        return storage.save(".", photo, "jpg").substring(2);
    }

    public void delete(String mediaReference) {
        storage.delete(mediaReference);
    }

    public byte[] read(String mediaReference) {
        return storage.read(mediaReference);
    }
}
