package com.formai.api.recognition.application.internal.outboundservices.photos;

import static org.assertj.core.api.Assertions.*;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.awt.Color;
import java.awt.image.BufferedImage;
import java.io.ByteArrayOutputStream;
import java.nio.file.Files;
import java.nio.file.Path;

import javax.imageio.ImageIO;

/**
 * ObjectStoragePhotoServiceTest verifies the context contract.
 *
 * @author Gonzalo Quedena
 */
class ObjectStoragePhotoServiceTest {
    @TempDir Path temp;

    private byte[] photo(Color color) throws Exception {
        var image = new BufferedImage(30, 30, BufferedImage.TYPE_INT_RGB);
        var g = image.createGraphics();
        g.setColor(color);
        g.fillRect(0, 0, 30, 30);
        g.dispose();
        var out = new ByteArrayOutputStream();
        ImageIO.write(image, "jpg", out);
        return out.toByteArray();
    }

    @Test
    void storesAndDeletesInPrivateFolder() throws Exception {
        var service = new ObjectStoragePhotoService(temp.toString());
        var bytes = photo(Color.RED);
        var reference = service.store(bytes);
        assertThat(Files.exists(temp.resolve("recognition-photos").resolve(reference))).isTrue();
        assertThat(service.read(reference)).isEqualTo(bytes);
        assertThat(Files.exists(temp.resolve("machine-media").resolve(reference))).isFalse();
        service.delete(reference);
        assertThat(Files.exists(temp.resolve("recognition-photos").resolve(reference))).isFalse();
    }

    @Test
    void rejectsTraversal() {
        var service = new ObjectStoragePhotoService(temp.toString());
        assertThatThrownBy(() -> service.delete("../machine-media/public.jpg"))
                .isInstanceOf(IllegalArgumentException.class);
    }

    @Test
    void rejectsOversizedOrInvalidPhotos() {
        var service = new ObjectStoragePhotoService(temp.toString());
        assertThatThrownBy(() -> service.store(new byte[10 * 1024 * 1024 + 1]))
                .isInstanceOf(IllegalArgumentException.class);
        assertThatThrownBy(() -> service.store(new byte[] {1}))
                .isInstanceOf(IllegalArgumentException.class);
    }
}
