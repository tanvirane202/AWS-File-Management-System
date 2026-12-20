package com.filemanagement.filesystem.controllers;

import java.util.Set;

import org.springframework.http.ResponseEntity;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;

import com.filemanagement.filesystem.entity.FilePermission;
import com.filemanagement.filesystem.entity.PermissionType;
import com.filemanagement.filesystem.services.FilePermissionService;

@RestController
@RequestMapping("/api/files")
public class FilePermissionController {

    private final FilePermissionService service;

    public FilePermissionController(FilePermissionService service) {
        this.service = service;
    }

    @PostMapping("/{fileId}/share")
    public ResponseEntity<FilePermission> shareFile(
            @PathVariable Long fileId,
            @RequestParam Long userId,
            @RequestParam Set<PermissionType> permissions,
            Authentication authentication) {

        if (permissions == null || permissions.isEmpty()) {
            throw new IllegalArgumentException(
                    "At least one permission is required"
            );
        }

        FilePermission result = service.shareFile(
                fileId,
                userId,
                permissions,
                authentication.getName()
        );

        return ResponseEntity.ok(result);
    }

    @DeleteMapping("/{fileId}/revoke/{userId}")
    public ResponseEntity<String> revokeAccess(
            @PathVariable Long fileId,
            @PathVariable Long userId,
            Authentication authentication) {

        service.revokeAccess(
                fileId,
                userId,
                authentication.getName()
        );

        return ResponseEntity.ok(
                "File access revoked successfully"
        );
    }
}
