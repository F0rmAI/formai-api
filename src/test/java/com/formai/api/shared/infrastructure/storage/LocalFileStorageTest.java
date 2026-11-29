package com.formai.api.shared.infrastructure.storage;

import static org.assertj.core.api.Assertions.*;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.nio.file.Files;
import java.nio.file.Path;

/**
 * LocalFileStorageTest verifies the context contract.
 *
 * @author Gonzalo Quedena
 */
class LocalFileStorageTest {
    @TempDir Path temp;

    @Test
    void cannotWriteReadOrDeleteOutsideRoot() {
        var storage = new LocalFileStorage(temp);
        assertThatThrownBy(() -> storage.read("../file"))
                .isInstanceOf(IllegalArgumentException.class);
        assertThatThrownBy(() -> storage.delete("../file"))
                .isInstanceOf(IllegalArgumentException.class);
        assertThatThrownBy(() -> storage.save("../", new byte[] {1}, "jpg"))
                .isInstanceOf(IllegalArgumentException.class);
    }

    @Test
    void rejectsSymbolicLinkEscape() throws Exception {
        var root = Files.createDirectory(temp.resolve("root"));
        Files.createSymbolicLink(root.resolve("escape"), temp);
        var storage = new LocalFileStorage(root);
        assertThatThrownBy(() -> storage.save("escape", new byte[] {1}, "jpg"))
                .isInstanceOf(IllegalArgumentException.class);
    }

    @Test
    void createsUniqueReferencesAndPreservesContents() {
        var storage = new LocalFileStorage(temp);
        var first = storage.save("photos", new byte[] {1, 2}, "jpg");
        var second = storage.save("photos", new byte[] {3}, "jpg");
        assertThat(first).isNotEqualTo(second);
        assertThat(storage.read(first)).containsExactly((byte) 1, (byte) 2);
        storage.delete(first);
        assertThat(Files.exists(temp.resolve(first))).isFalse();
    }
}
