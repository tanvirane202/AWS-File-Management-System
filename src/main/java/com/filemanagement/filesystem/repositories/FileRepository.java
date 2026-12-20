package com.filemanagement.filesystem.repositories;




import org.springframework.data.jpa.repository.JpaRepository;

import com.filemanagement.filesystem.entity.File;

public interface FileRepository extends JpaRepository<File, Long> {

}
