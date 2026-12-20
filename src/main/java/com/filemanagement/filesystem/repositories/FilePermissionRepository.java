package com.filemanagement.filesystem.repositories;



import java.util.Optional;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import com.filemanagement.filesystem.entity.FilePermission;

@Repository
public interface FilePermissionRepository extends JpaRepository<FilePermission, Long> {

    Optional<FilePermission> findByFileIdAndUserId(Long fileId, Long userId);

    boolean existsByFileIdAndUserId(Long fileId, Long userId);

    void deleteByFileIdAndUserId(Long fileId, Long userId);
}
