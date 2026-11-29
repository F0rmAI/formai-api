package com.formai.api.catalog.application.internal.outboundservices.media;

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
 * ObjectStorageMediaServiceTest verifies the context contract.
 *
 * @author Gonzalo Quedena
 */
class ObjectStorageMediaServiceTest {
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
    void savesJpegUnderPublicModuleFolder() throws Exception {
        var service = new ObjectStorageMediaService(temp.toString(), "https://example.test/media/");
        var reference = service.store(photo(Color.RED), "image/jpeg");
        assertThat(reference).endsWith(".jpg");
        assertThat(Files.exists(temp.resolve("machine-media").resolve(reference))).isTrue();
        assertThat(service.publicUrl(reference))
                .isEqualTo("https://example.test/media/" + reference);
        service.delete(reference);
        assertThat(Files.exists(temp.resolve("machine-media").resolve(reference))).isFalse();
    }

    @Test
    void savesOnlyMp4Signature() {
        var service = new ObjectStorageMediaService(temp.toString(), "/media");
        byte[] mp4 = {0, 0, 0, 12, 'f', 't', 'y', 'p', 'i', 's', 'o', 'm'};
        assertThat(service.store(mp4, "video/mp4")).endsWith(".mp4");
        assertThatThrownBy(() -> service.store(new byte[] {1}, "video/mp4"))
                .isInstanceOf(IllegalArgumentException.class);
    }

    @Test
    void rejectsWrongTypesAndCorruptJpeg() {
        var service = new ObjectStorageMediaService(temp.toString(), "/media");
        assertThatThrownBy(() -> service.store(new byte[] {1}, "image/png"))
                .isInstanceOf(IllegalArgumentException.class);
        assertThatThrownBy(() -> service.store(new byte[] {1}, "image/jpeg"))
                .isInstanceOf(IllegalArgumentException.class);
    }

    @Test
    void enforcesPhotoAndAnimationLimits() {
        var service = new ObjectStorageMediaService(temp.toString(), "/media");
        assertThatThrownBy(() -> service.store(new byte[10 * 1024 * 1024 + 1], "image/jpeg"))
                .isInstanceOf(IllegalArgumentException.class);
        assertThatThrownBy(() -> service.store(new byte[20 * 1024 * 1024 + 1], "video/mp4"))
                .isInstanceOf(IllegalArgumentException.class);
    }

    @Test
    void publicUrlRejectsTraversal() {
        var service = new ObjectStorageMediaService(temp.toString(), "/media");
        assertThatThrownBy(() -> service.publicUrl("../../secret"))
                .isInstanceOf(IllegalArgumentException.class);
        assertThatThrownBy(() -> service.publicUrl(temp.toAbsolutePath().toString()))
                .isInstanceOf(IllegalArgumentException.class);
    }
}
