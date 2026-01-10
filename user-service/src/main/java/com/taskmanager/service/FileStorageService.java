package com.taskmanager.service;

import org.springframework.web.multipart.MultipartFile;

/**
 * Service interface for file storage operations.
 */
public interface FileStorageService {
    
    /**
     * Stores a file and returns the storage key/path.
     * 
     * @param file the file to store
     * @param userId the user ID (used for organizing files)
     * @return the storage key/path for the stored file
     */
    String storeFile(MultipartFile file, Long userId);
    
    /**
     * Deletes a file from storage.
     * 
     * @param fileKey the storage key/path of the file to delete
     * @return true if file was deleted, false if file didn't exist
     */
    boolean deleteFile(String fileKey);
    
    /**
     * Validates a file for upload (type, size, mime type).
     * 
     * @param file the file to validate
     * @throws IllegalArgumentException if validation fails
     */
    void validateFile(MultipartFile file);
}
