package com.formai.api.shared.infrastructure.storage;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardOpenOption;
import java.util.UUID;

/**
 * Stores generated references under a private root, rejecting traversal and symbolic links.
 *
 * @author Gonzalo Quedena
 */
public class LocalFileStorage {
    private final Path root;

    public LocalFileStorage(Path root) {
        this.root = root.toAbsolutePath().normalize();
    }

    public String save(String folder, byte[] content, String extension) {
        String reference = folder + "/" + UUID.randomUUID() + "." + extension;
        try {
            var target = resolveSafely(reference);
            Files.createDirectories(target.getParent());
            resolveSafely(reference);
            Files.write(target, content, StandardOpenOption.CREATE_NEW);
            return reference;
        } catch (IOException ex) {
            throw new IllegalStateException("Could not store file", ex);
        }
    }

    public byte[] read(String reference) {
        try {
            return Files.readAllBytes(resolveSafely(reference));
        } catch (IOException ex) {
            throw new IllegalStateException("Could not read file", ex);
        }
    }

    public void delete(String reference) {
        try {
            Files.deleteIfExists(resolveSafely(reference));
        } catch (IOException ex) {
            throw new IllegalStateException("Could not delete file", ex);
        }
    }

    public Path resolveSafely(String reference) {
        if (reference == null || reference.isBlank() || Path.of(reference).isAbsolute())
            throw new IllegalArgumentException("Invalid media reference");
        var target = root.resolve(reference).normalize();
        if (!target.startsWith(root) || target.equals(root))
            throw new IllegalArgumentException("Invalid media reference");
        // A writable storage volume must not allow a symlink to escape its configured root.
        for (Path current = target;
                current != null && current.startsWith(root);
                current = current.getParent()) {
            if (Files.isSymbolicLink(current))
                throw new IllegalArgumentException(
                        "Symbolic links are not allowed in file storage");
        }
        return target;
    }
}
