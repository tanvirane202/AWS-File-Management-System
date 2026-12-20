package com.filemanagement.filesystem.services;



import java.io.IOException;
import java.time.LocalDateTime;
import java.util.List;
import java.util.UUID;

import org.springframework.core.io.InputStreamResource;
import org.springframework.core.io.Resource;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.authentication.AnonymousAuthenticationToken;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.multipart.MultipartFile;

import com.filemanagement.filesystem.entity.File;
import com.filemanagement.filesystem.repositories.FileRepository;

@Service
public class FileService {

    private final FileRepository fileRepository;
    private final S3StorageService s3StorageService;

    public FileService(
            FileRepository fileRepository,
            S3StorageService s3StorageService) {
        this.fileRepository = fileRepository;
        this.s3StorageService = s3StorageService;
    }

    public File uploadFile(MultipartFile multipartFile)
            throws IOException {

        Authentication authentication =
                SecurityContextHolder.getContext().getAuthentication();

        if (authentication == null
                || !authentication.isAuthenticated()
                || authentication instanceof AnonymousAuthenticationToken) {
            throw new AccessDeniedException(
                    "User must be authenticated to upload files");
        }

        if (multipartFile == null || multipartFile.isEmpty()) {
            throw new IllegalArgumentException(
                    "Please select a valid file");
        }

        String originalFilename = multipartFile.getOriginalFilename();

        if (originalFilename == null || originalFilename.isBlank()) {
            throw new IllegalArgumentException("Invalid file name");
        }

        String safeFilename = originalFilename.replace('\\', '/');
        safeFilename = safeFilename.substring(
                safeFilename.lastIndexOf('/') + 1);

        if (safeFilename.isBlank()
                || safeFilename.equals(".")
                || safeFilename.equals("..")) {
            throw new IllegalArgumentException("Invalid file name");
        }

        String uploadedBy = authentication.getName();

        String storedFilename =
                UUID.randomUUID() + "_" + safeFilename;

        String s3Key = "uploads/" + storedFilename;

        boolean uploadedToS3 = false;

        try {
            s3StorageService.uploadFile(
                    s3Key,
                    multipartFile.getInputStream(),
                    multipartFile.getSize(),
                    multipartFile.getContentType()
            );

            uploadedToS3 = true;

            File file = new File();
            file.setOriginalFilename(safeFilename);
            file.setStoredFilename(storedFilename);
            file.setContentType(multipartFile.getContentType());
            file.setFileSize(multipartFile.getSize());
            file.setStoragePath(s3Key);
            file.setUploadedBy(uploadedBy);
            file.setUploadedAt(LocalDateTime.now());

            return fileRepository.save(file);

        } catch (RuntimeException e) {

            if (uploadedToS3) {
                try {
                    s3StorageService.deleteFile(s3Key);
                } catch (RuntimeException cleanupException) {
                    e.addSuppressed(cleanupException);
                }
            }

            throw e;
        }
    }

    public List<File> getAllFiles() {
        return fileRepository.findAll();
    }

    public File getFileById(Long id) {
        return fileRepository.findById(id)
                .orElseThrow(() ->
                        new RuntimeException(
                                "File not found with id: " + id));
    }

    public Resource downloadFile(Long id) throws IOException {

        File file = getFileById(id);

        return new InputStreamResource(
                s3StorageService.downloadFile(file.getStoragePath())
        );
    }

    @Transactional
    public void deleteFile(Long id) {

        File file = getFileById(id);

        s3StorageService.deleteFile(file.getStoragePath());

        fileRepository.delete(file);
    }
}
