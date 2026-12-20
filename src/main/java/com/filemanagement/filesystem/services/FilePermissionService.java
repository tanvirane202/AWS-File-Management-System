package com.filemanagement.filesystem.services;




import java.time.LocalDateTime;
import java.util.HashSet;
import java.util.Set;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.filemanagement.filesystem.entity.File;
import com.filemanagement.filesystem.entity.FilePermission;
import com.filemanagement.filesystem.entity.PermissionType;
import com.filemanagement.filesystem.entity.User;

import com.filemanagement.filesystem.repositories.FilePermissionRepository;
import com.filemanagement.filesystem.repositories.FileRepository;
import com.filemanagement.filesystem.repositories.UserRepository;

@Service
public class FilePermissionService {

    private final FilePermissionRepository filePermissionRepository;
    private final FileRepository fileRepository;
    private final UserRepository userRepository;

    public FilePermissionService(
            FilePermissionRepository filePermissionRepository,
            FileRepository fileRepository,
            UserRepository userRepository) {

        this.filePermissionRepository = filePermissionRepository;
        this.fileRepository = fileRepository;
        this.userRepository = userRepository;
    }

    public Long getUserIdByEmail(String email) {

        return userRepository.findByEmail(email)
                .map(User::getId)
                .orElseThrow(() ->
                        new RuntimeException("User not found"));
    }

    @Transactional
    public FilePermission shareFile(
            Long fileId,
            Long userId,
            Set<PermissionType> permissions,
            String uploadedBy) {

        if (permissions == null || permissions.isEmpty()) {
            throw new IllegalArgumentException(
                    "At least one permission is required");
        }

        File file = fileRepository.findById(fileId)
                .orElseThrow(() ->
                        new RuntimeException("File not found"));

        if (file.getUploadedBy() == null ||
                !file.getUploadedBy().equalsIgnoreCase(uploadedBy)) {

            throw new RuntimeException(
                    "Only file owner can share this file");
        }

        User owner = userRepository.findByEmail(uploadedBy)
                .orElseThrow(() ->
                        new RuntimeException("Owner not found"));

        if (owner.getId().equals(userId)) {
            throw new IllegalArgumentException(
                    "Cannot share file with yourself");
        }

        if (!userRepository.existsById(userId)) {
            throw new RuntimeException("User not found");
        }

        FilePermission permission = filePermissionRepository
                .findByFileIdAndUserId(fileId, userId)
                .orElseGet(FilePermission::new);

        permission.setFileId(fileId);
        permission.setUserId(userId);
        permission.setPermissions(new HashSet<>(permissions));
        permission.setGrantedAt(LocalDateTime.now());

        return filePermissionRepository.save(permission);
    }

@Transactional(readOnly = true)
public boolean hasPermission(
        Long fileId,
        Long userId,
        PermissionType permissionType) {

    File file = fileRepository.findById(fileId)
            .orElseThrow(() ->
                    new RuntimeException("File not found"));

   
    if (file.getUploadedBy() != null) {

        User owner = userRepository.findByEmail(
                file.getUploadedBy()).orElse(null);

        if (owner != null && owner.getId().equals(userId)) {
            return true;
        }
    }

    
    return filePermissionRepository
            .findByFileIdAndUserId(fileId, userId)
            .map(permission ->
                    permission.getPermissions() != null &&
                    permission.getPermissions().contains(permissionType))
            .orElse(false);
}


    @Transactional
    public void revokeAccess(
            Long fileId,
            Long userId,
            String uploadedBy) {

        File file = fileRepository.findById(fileId)
                .orElseThrow(() ->
                        new RuntimeException("File not found"));

        if (file.getUploadedBy() == null ||
                !file.getUploadedBy().equalsIgnoreCase(uploadedBy)) {

            throw new RuntimeException(
                    "Only file owner can revoke access");
        }

        FilePermission permission = filePermissionRepository
                .findByFileIdAndUserId(fileId, userId)
                .orElseThrow(() ->
                        new RuntimeException("Permission not found"));

        filePermissionRepository.delete(permission);
    }
}
