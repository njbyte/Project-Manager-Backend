package com.taskmanager.service;

import com.taskmanager.exceptions.FileStorageException;
import jakarta.annotation.PostConstruct;
import java.io.IOException;
import java.io.InputStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.nio.file.StandardCopyOption;
import java.util.Set;
import java.util.UUID;
import lombok.extern.slf4j.Slf4j;
import org.apache.tika.Tika;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import org.springframework.util.StringUtils;
import org.springframework.web.multipart.MultipartFile;

/**
 * File storage service implementation that stores files on the local filesystem.
 * Files are stored outside the application directory for security and persistence.
 */
@Service
@Slf4j
public class FileStorageServiceImpl implements FileStorageService {

    private static final Set<String> ALLOWED_CONTENT_TYPES = Set.of(
            "image/jpeg",
            "image/png",
            "image/gif",
            "image/webp"
    );

    private static final Set<String> ALLOWED_EXTENSIONS = Set.of(
            "jpg", "jpeg", "png", "gif", "webp"
    );

    private static final long MAX_FILE_SIZE = 5 * 1024 * 1024; // 5 MB

    @Value("${app.file-storage.base-path:C:/OutsideProgramFiles/images}")
    private String basePath;

    private Path storageLocation;
    private final Tika tika = new Tika();

    @PostConstruct
    public void init() {
        storageLocation = Paths.get(basePath).toAbsolutePath().normalize();
        try {
            Files.createDirectories(storageLocation);
            log.info("File storage initialized at: {}", storageLocation);
        } catch (IOException e) {
            throw new FileStorageException("Could not create file storage directory: " + basePath, e);
        }
    }

    @Override
    public String storeFile(MultipartFile file, Long userId) {
        validateFile(file);

        // Generate unique filename
        String originalFilename = StringUtils.cleanPath(file.getOriginalFilename());
        String extension = getFileExtension(originalFilename);
        String uniqueFilename = UUID.randomUUID().toString() + "." + extension;

        // Create user-specific subdirectory
        Path userDirectory = storageLocation.resolve("users").resolve(String.valueOf(userId));
        try {
            Files.createDirectories(userDirectory);
        } catch (IOException e) {
            throw new FileStorageException("Could not create user directory", e);
        }

        // Store the file
        Path targetLocation = userDirectory.resolve(uniqueFilename);
        try (InputStream inputStream = file.getInputStream()) {
            Files.copy(inputStream, targetLocation, StandardCopyOption.REPLACE_EXISTING);
            log.info("Stored file: {} for user: {}", uniqueFilename, userId);
        } catch (IOException e) {
            throw new FileStorageException("Could not store file: " + uniqueFilename, e);
        }

        // Return relative path as the storage key
        return "users/" + userId + "/" + uniqueFilename;
    }

    @Override
    public boolean deleteFile(String fileKey) {
        if (fileKey == null || fileKey.isBlank()) {
            return false;
        }

        Path filePath = storageLocation.resolve(fileKey).normalize();

        // Security check: ensure the path is within the storage location
        if (!filePath.startsWith(storageLocation)) {
            log.warn("Attempted to delete file outside storage location: {}", fileKey);
            return false;
        }

        try {
            boolean deleted = Files.deleteIfExists(filePath);
            if (deleted) {
                log.info("Deleted file: {}", fileKey);
            }
            return deleted;
        } catch (IOException e) {
            log.error("Failed to delete file: {}", fileKey, e);
            return false;
        }
    }

    @Override
    public Path getFilePath(String fileKey) {
        if (fileKey == null || fileKey.isBlank()) {
            return null;
        }

        Path filePath = storageLocation.resolve(fileKey).normalize();

        // Security check: ensure the path is within the storage location
        if (!filePath.startsWith(storageLocation)) {
            log.warn("Attempted to access file outside storage location: {}", fileKey);
            return null;
        }

        return filePath;
    }

    @Override
    public void validateFile(MultipartFile file) {
        if (file == null || file.isEmpty()) {
            throw new IllegalArgumentException("File is empty or null");
        }

        // Validate file size
        if (file.getSize() > MAX_FILE_SIZE) {
            throw new IllegalArgumentException(
                    "File size exceeds maximum allowed size of " + (MAX_FILE_SIZE / (1024 * 1024)) + " MB");
        }

        // Validate file extension
        String originalFilename = file.getOriginalFilename();
        if (originalFilename == null || originalFilename.isBlank()) {
            throw new IllegalArgumentException("File must have a filename");
        }

        String extension = getFileExtension(originalFilename).toLowerCase();
        if (!ALLOWED_EXTENSIONS.contains(extension)) {
            throw new IllegalArgumentException(
                    "File type not allowed. Allowed types: " + String.join(", ", ALLOWED_EXTENSIONS));
        }

        // Validate Content-Type header
        String contentType = file.getContentType();
        if (contentType == null || !ALLOWED_CONTENT_TYPES.contains(contentType.toLowerCase())) {
            throw new IllegalArgumentException(
                    "Invalid content type. Allowed types: " + String.join(", ", ALLOWED_CONTENT_TYPES));
        }

        // Validate actual file content (MIME detection)
        try (InputStream inputStream = file.getInputStream()) {
            String detectedMimeType = tika.detect(inputStream, originalFilename);
            if (!ALLOWED_CONTENT_TYPES.contains(detectedMimeType)) {
                throw new IllegalArgumentException(
                        "File content does not match an allowed image type. Detected: " + detectedMimeType);
            }
        } catch (IOException e) {
            throw new IllegalArgumentException("Could not read file for validation", e);
        }
    }

    private String getFileExtension(String filename) {
        if (filename == null || !filename.contains(".")) {
            return "";
        }
        return filename.substring(filename.lastIndexOf('.') + 1);
    }
}
