package com.taskmanager.service;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import org.springframework.mock.web.MockMultipartFile;
import org.springframework.test.util.ReflectionTestUtils;

class FileStorageServiceImplTest {

    private FileStorageServiceImpl fileStorageService;

    @TempDir
    Path tempDir;

    @BeforeEach
    void setUp() {
        fileStorageService = new FileStorageServiceImpl();
        // Use reflection to set the basePath to our temp directory
        ReflectionTestUtils.setField(fileStorageService, "basePath", tempDir.toString());
        fileStorageService.init();
    }

    @AfterEach
    void tearDown() throws IOException {
        // Clean up test files
        if (Files.exists(tempDir)) {
            Files.walk(tempDir)
                .sorted((a, b) -> b.compareTo(a))
                .forEach(path -> {
                    try {
                        Files.deleteIfExists(path);
                    } catch (IOException ignored) {}
                });
        }
    }

    @Test
    void storeFile_ShouldStoreFileSuccessfully() {
        // Arrange
        Long userId = 1L;
        // Create a valid JPEG file with proper header bytes
        byte[] jpegHeader = new byte[]{(byte) 0xFF, (byte) 0xD8, (byte) 0xFF, (byte) 0xE0};
        MockMultipartFile file = new MockMultipartFile(
                "file", "test.jpg", "image/jpeg", jpegHeader);

        // Act
        String result = fileStorageService.storeFile(file, userId);

        // Assert
        assertNotNull(result);
        assertTrue(result.startsWith("users/1/"));
        assertTrue(result.endsWith(".jpg"));
        
        // Verify file exists
        Path storedFile = tempDir.resolve(result);
        assertTrue(Files.exists(storedFile));
    }

    @Test
    void storeFile_ShouldGenerateUniqueFilenames() {
        // Arrange
        Long userId = 1L;
        byte[] jpegHeader = new byte[]{(byte) 0xFF, (byte) 0xD8, (byte) 0xFF, (byte) 0xE0};
        MockMultipartFile file1 = new MockMultipartFile(
                "file", "test1.jpg", "image/jpeg", jpegHeader);
        MockMultipartFile file2 = new MockMultipartFile(
                "file", "test2.jpg", "image/jpeg", jpegHeader);

        // Act
        String result1 = fileStorageService.storeFile(file1, userId);
        String result2 = fileStorageService.storeFile(file2, userId);

        // Assert
        assertNotNull(result1);
        assertNotNull(result2);
        // Filenames should be different (UUID-based)
        assertFalse(result1.equals(result2));
    }

    @Test
    void deleteFile_ShouldDeleteExistingFile() throws IOException {
        // Arrange
        Long userId = 1L;
        byte[] jpegHeader = new byte[]{(byte) 0xFF, (byte) 0xD8, (byte) 0xFF, (byte) 0xE0};
        MockMultipartFile file = new MockMultipartFile(
                "file", "test.jpg", "image/jpeg", jpegHeader);
        String fileKey = fileStorageService.storeFile(file, userId);
        
        // Verify file exists before deletion
        assertTrue(Files.exists(tempDir.resolve(fileKey)));

        // Act
        boolean result = fileStorageService.deleteFile(fileKey);

        // Assert
        assertTrue(result);
        assertFalse(Files.exists(tempDir.resolve(fileKey)));
    }

    @Test
    void deleteFile_ShouldReturnFalse_WhenFileDoesNotExist() {
        // Act
        boolean result = fileStorageService.deleteFile("users/1/nonexistent.jpg");

        // Assert
        assertFalse(result);
    }

    @Test
    void deleteFile_ShouldReturnFalse_WhenFileKeyIsNull() {
        // Act
        boolean result = fileStorageService.deleteFile(null);

        // Assert
        assertFalse(result);
    }

    @Test
    void deleteFile_ShouldReturnFalse_WhenFileKeyIsBlank() {
        // Act
        boolean result = fileStorageService.deleteFile("   ");

        // Assert
        assertFalse(result);
    }

    @Test
    void validateFile_ShouldThrowException_WhenFileIsNull() {
        // Act & Assert
        assertThrows(IllegalArgumentException.class, 
                () -> fileStorageService.validateFile(null));
    }

    @Test
    void validateFile_ShouldThrowException_WhenFileIsEmpty() {
        // Arrange
        MockMultipartFile file = new MockMultipartFile(
                "file", "test.jpg", "image/jpeg", new byte[0]);

        // Act & Assert
        IllegalArgumentException exception = assertThrows(IllegalArgumentException.class,
                () -> fileStorageService.validateFile(file));
        assertEquals("File is empty or null", exception.getMessage());
    }

    @Test
    void validateFile_ShouldThrowException_WhenFileTooLarge() {
        // Arrange - Create a file larger than 5MB
        byte[] largeContent = new byte[6 * 1024 * 1024]; // 6MB
        MockMultipartFile file = new MockMultipartFile(
                "file", "test.jpg", "image/jpeg", largeContent);

        // Act & Assert
        IllegalArgumentException exception = assertThrows(IllegalArgumentException.class,
                () -> fileStorageService.validateFile(file));
        assertTrue(exception.getMessage().contains("exceeds maximum allowed size"));
    }

    @Test
    void validateFile_ShouldThrowException_WhenInvalidExtension() {
        // Arrange
        MockMultipartFile file = new MockMultipartFile(
                "file", "test.txt", "text/plain", "text content".getBytes());

        // Act & Assert
        IllegalArgumentException exception = assertThrows(IllegalArgumentException.class,
                () -> fileStorageService.validateFile(file));
        assertTrue(exception.getMessage().contains("File type not allowed"));
    }

    @Test
    void validateFile_ShouldThrowException_WhenInvalidContentType() {
        // Arrange
        MockMultipartFile file = new MockMultipartFile(
                "file", "test.jpg", "text/plain", "not an image".getBytes());

        // Act & Assert
        IllegalArgumentException exception = assertThrows(IllegalArgumentException.class,
                () -> fileStorageService.validateFile(file));
        assertTrue(exception.getMessage().contains("Invalid content type"));
    }

    @Test
    void validateFile_ShouldThrowException_WhenFilenameIsBlank() {
        // Arrange
        MockMultipartFile file = new MockMultipartFile(
                "file", "", "image/jpeg", "content".getBytes());

        // Act & Assert
        IllegalArgumentException exception = assertThrows(IllegalArgumentException.class,
                () -> fileStorageService.validateFile(file));
        assertEquals("File must have a filename", exception.getMessage());
    }

    @Test
    void validateFile_ShouldAcceptValidJpegFile() {
        // Arrange - Create valid JPEG header bytes
        byte[] jpegHeader = new byte[]{(byte) 0xFF, (byte) 0xD8, (byte) 0xFF, (byte) 0xE0};
        MockMultipartFile file = new MockMultipartFile(
                "file", "test.jpg", "image/jpeg", jpegHeader);

        // Act & Assert - Should not throw
        fileStorageService.validateFile(file);
    }

    @Test
    void validateFile_ShouldAcceptValidPngFile() {
        // Arrange - Create valid PNG header bytes
        byte[] pngHeader = new byte[]{(byte) 0x89, 0x50, 0x4E, 0x47, 0x0D, 0x0A, 0x1A, 0x0A};
        MockMultipartFile file = new MockMultipartFile(
                "file", "test.png", "image/png", pngHeader);

        // Act & Assert - Should not throw
        fileStorageService.validateFile(file);
    }
}
