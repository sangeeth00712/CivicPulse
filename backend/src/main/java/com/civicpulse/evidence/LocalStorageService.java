package com.civicpulse.evidence;

import com.civicpulse.common.BadRequestException;
import com.civicpulse.common.ResourceNotFoundException;
import com.civicpulse.config.AppProperties;
import org.springframework.core.io.Resource;
import org.springframework.core.io.UrlResource;
import org.springframework.stereotype.Service;

import java.io.IOException;
import java.net.MalformedURLException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;

/**
 * Local filesystem storage outside publicly served web directories, with path-traversal protection.
 */
@Service
public class LocalStorageService implements StorageService {

    private final Path rootDir;

    public LocalStorageService(AppProperties appProperties) {
        this.rootDir = Paths.get(appProperties.getStorage().getLocalDir()).toAbsolutePath().normalize();
    }

    @Override
    public void store(Long issueId, String storedFilename, byte[] content) {
        Path targetPath = resolveSafePath(issueId, storedFilename);
        try {
            Files.createDirectories(targetPath.getParent());
            Files.write(targetPath, content);
        } catch (IOException ex) {
            throw new IllegalStateException("Failed to persist evidence file", ex);
        }
    }

    @Override
    public Resource loadAsResource(Long issueId, String storedFilename) {
        Path targetPath = resolveSafePath(issueId, storedFilename);
        if (!Files.exists(targetPath) || !Files.isReadable(targetPath)) {
            throw new ResourceNotFoundException("Evidence image file not found");
        }
        try {
            return new UrlResource(targetPath.toUri());
        } catch (MalformedURLException ex) {
            throw new ResourceNotFoundException("Evidence image path invalid");
        }
    }

    private Path resolveSafePath(Long issueId, String storedFilename) {
        if (storedFilename == null || storedFilename.contains("..") || storedFilename.contains("/") || storedFilename.contains("\\")) {
            throw new BadRequestException("Invalid storage filename");
        }
        Path issueDir = rootDir.resolve("issues").resolve(String.valueOf(issueId)).normalize();
        Path resolved = issueDir.resolve(storedFilename).normalize();
        if (!resolved.startsWith(rootDir)) {
            throw new BadRequestException("Path traversal detected");
        }
        return resolved;
    }
}
