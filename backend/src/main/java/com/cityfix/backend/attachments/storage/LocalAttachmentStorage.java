package com.cityfix.backend.attachments.storage;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.nio.file.StandardOpenOption;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.core.io.FileSystemResource;
import org.springframework.core.io.Resource;
import org.springframework.stereotype.Component;

@Component
public class LocalAttachmentStorage {

    private static final Logger LOG = LoggerFactory.getLogger(LocalAttachmentStorage.class);

    private final Path rootDir;

    public LocalAttachmentStorage(@Value("${cityfix.attachments.storage-dir:./uploads}") String storageDir) {
        this.rootDir = Paths.get(storageDir).toAbsolutePath().normalize();
    }

    public void store(String storageKey, byte[] content) {
        Path target = resolveSafePath(storageKey);
        try {
            Files.createDirectories(rootDir);
            Files.write(target, content, StandardOpenOption.CREATE_NEW, StandardOpenOption.WRITE);
        } catch (IOException ex) {
            throw new IllegalStateException("Failed to write attachment file to storage", ex);
        }
    }

    public Resource load(String storageKey) {
        Path target = resolveSafePath(storageKey);
        if (!Files.exists(target) || !Files.isRegularFile(target)) {
            return null;
        }
        return new FileSystemResource(target);
    }

    public void deleteQuietly(String storageKey) {
        try {
            Path target = resolveSafePath(storageKey);
            Files.deleteIfExists(target);
        } catch (Exception ex) {
            LOG.error("Failed to delete attachment file {}", storageKey, ex);
        }
    }

    public Path getRootDir() {
        return rootDir;
    }

    private Path resolveSafePath(String storageKey) {
        if (storageKey == null || storageKey.isBlank()
                || storageKey.contains("/") || storageKey.contains("\\") || storageKey.contains("..")) {
            throw new IllegalArgumentException("Unsafe storage key");
        }
        Path resolved = rootDir.resolve(storageKey).normalize();
        if (!resolved.startsWith(rootDir)) {
            throw new IllegalArgumentException("Resolved path escapes storage root");
        }
        return resolved;
    }
}
