package com.filemanagement.filesystem.controllers;

import java.io.IOException;
import java.util.List;

import org.springframework.core.io.Resource;
import org.springframework.http.ContentDisposition;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;

import com.filemanagement.filesystem.dto.FileResponse;
import com.filemanagement.filesystem.entity.File;
import com.filemanagement.filesystem.entity.PermissionType;

import com.filemanagement.filesystem.services.FilePermissionService;
import com.filemanagement.filesystem.services.FileService;

@RestController
@RequestMapping("/api/files")
public class FileController {

    private final FileService fileService;
    private final FilePermissionService permissionService;

    public FileController(
            FileService fileService,
            FilePermissionService permissionService) {

        this.fileService = fileService;
        this.permissionService = permissionService;
    }

    private FileResponse convertToResponse(File file) {

        return new FileResponse(
                file.getId(),
                file.getOriginalFilename(),
                file.getContentType(),
                file.getFileSize(),
                file.getUploadedBy(),
                file.getUploadedAt()
        );
    }

    private boolean isOwner(
            File file,
            Authentication authentication) {

        return file != null
                && authentication != null
                && file.getUploadedBy() != null
                && file.getUploadedBy().equalsIgnoreCase(
                        authentication.getName());
    }

    private boolean hasAccess(
            File file,
            Authentication authentication,
            PermissionType permission) {

        if (file == null || authentication == null) {
            return false;
        }

        if (isOwner(file, authentication)) {
            return true;
        }

        Long userId = permissionService.getUserIdByEmail(
                authentication.getName());

        if (userId == null) {
            return false;
        }

        return permissionService.hasPermission(
                file.getId(),
                userId,
                permission
        );
    }

   
    @PostMapping("/upload")
    public ResponseEntity<?> uploadFile(
            @RequestParam("file") MultipartFile file,
            Authentication authentication) {

        if (authentication == null) {
            return ResponseEntity.status(HttpStatus.UNAUTHORIZED)
                    .body("Please login first");
        }

        if (file == null || file.isEmpty()) {
            return ResponseEntity.badRequest()
                    .body("Please select a file");
        }

        try {

            File uploadedFile = fileService.uploadFile(file);

            return ResponseEntity.status(HttpStatus.CREATED)
                    .body(convertToResponse(uploadedFile));

        } catch (IOException e) {

            return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR)
                    .body("File upload failed: " + e.getMessage());
        }
    }

    
    @GetMapping
    public ResponseEntity<List<FileResponse>> getAllFiles(
            Authentication authentication) {

        if (authentication == null || !authentication.isAuthenticated()) {
            return ResponseEntity.status(HttpStatus.UNAUTHORIZED).build();
        }

        String email = authentication.getName();

        List<FileResponse> response = fileService.getAllFiles()
                .stream()
                .filter(file -> {

                   
                    if (file.getUploadedBy() != null &&
                            file.getUploadedBy().equalsIgnoreCase(email)) {
                        return true;
                    }

            
                    Long userId = permissionService.getUserIdByEmail(email);

                    return permissionService.hasPermission(
                            file.getId(),
                            userId,
                            PermissionType.READ
                    );
                })
                .map(this::convertToResponse)
                .toList();

        return ResponseEntity.ok(response);
    }
    
    @GetMapping("/{id}")
    public ResponseEntity<?> getFileById(
            @PathVariable Long id,
            Authentication authentication) {

        if (authentication == null) {
            return ResponseEntity.status(HttpStatus.UNAUTHORIZED)
                    .build();
        }

        File file;

        try {
            file = fileService.getFileById(id);
        } catch (RuntimeException e) {
            return ResponseEntity.notFound().build();
        }

        if (!hasAccess(file, authentication, PermissionType.READ)) {
            return ResponseEntity.status(HttpStatus.FORBIDDEN)
                    .body("You do not have READ permission");
        }

        return ResponseEntity.ok(convertToResponse(file));
    }

    
    @GetMapping("/{id}/download")
    public ResponseEntity<?> downloadFile(
            @PathVariable Long id,
            Authentication authentication) throws IOException {

        if (authentication == null) {
            return ResponseEntity.status(HttpStatus.UNAUTHORIZED)
                    .build();
        }

        File file;

        try {
            file = fileService.getFileById(id);
        } catch (RuntimeException e) {
            return ResponseEntity.notFound().build();
        }

        if (!hasAccess(file, authentication, PermissionType.READ)) {
            return ResponseEntity.status(HttpStatus.FORBIDDEN)
                    .body("You do not have READ permission");
        }

        Resource resource = fileService.downloadFile(id);

        ContentDisposition disposition =
                ContentDisposition.attachment()
                        .filename(file.getOriginalFilename())
                        .build();

        return ResponseEntity.ok()
                .header(
                        HttpHeaders.CONTENT_DISPOSITION,
                        disposition.toString())
                .header(
                        HttpHeaders.CONTENT_TYPE,
                        file.getContentType() != null
                                ? file.getContentType()
                                : "application/octet-stream")
                .body(resource);
    }

    
    @DeleteMapping("/{id}")
    public ResponseEntity<?> deleteFile(
            @PathVariable Long id,
            Authentication authentication) throws IOException {

        if (authentication == null) {
            return ResponseEntity.status(HttpStatus.UNAUTHORIZED)
                    .body("Please login first");
        }

        File file;

        try {
            file = fileService.getFileById(id);
        } catch (RuntimeException e) {
            return ResponseEntity.notFound().build();
        }

        if (!hasAccess(file, authentication, PermissionType.MODIFY)) {
            return ResponseEntity.status(HttpStatus.FORBIDDEN)
                    .body("You do not have DELETE permission");
        }

        fileService.deleteFile(id);

        return ResponseEntity.ok("File deleted successfully");
    }
}
