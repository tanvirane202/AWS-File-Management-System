package com.filemanagement.filesystem.controllers;



import java.io.IOException;
import java.util.UUID;

import org.springframework.http.ContentDisposition;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.servlet.mvc.method.annotation.StreamingResponseBody;
import org.springframework.web.server.ResponseStatusException;
import org.springframework.web.multipart.MultipartFile;

import com.filemanagement.filesystem.services.S3StorageService;

@RestController
@RequestMapping("/api/s3")
public class S3Controller {

    private final S3StorageService s3StorageService;

    public S3Controller(S3StorageService s3StorageService) {
        this.s3StorageService = s3StorageService;
    }

    @PostMapping("/upload")
    public ResponseEntity<String> uploadFile(
            @RequestParam("file") MultipartFile file) {

        if (file == null || file.isEmpty()) {
            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "Please select a valid file."
            );
        }

        String originalFilename = file.getOriginalFilename();

        if (originalFilename == null || originalFilename.isBlank()) {
            originalFilename = "uploaded-file";
        }

        
        String safeFilename = originalFilename.replaceAll(
                "[^a-zA-Z0-9._-]", "_"
        );

        String key = "uploads/" + UUID.randomUUID()
                + "_" + safeFilename;

        try (var inputStream = file.getInputStream()) {

            s3StorageService.uploadFile(
                    key,
                    inputStream,
                    file.getSize(),
                    file.getContentType()
            );

        } catch (IOException ex) {
            throw new ResponseStatusException(
                    HttpStatus.INTERNAL_SERVER_ERROR,
                    "Unable to read uploaded file.",
                    ex
            );
        }

        return ResponseEntity.ok(
                "File uploaded successfully to S3. Key: " + key
        );
    }

    @GetMapping("/download")
    public ResponseEntity<StreamingResponseBody> downloadFile(
            @RequestParam String key) {

        validateKey(key);

        String filename = key.substring(
                key.lastIndexOf('/') + 1
        );

        StreamingResponseBody responseBody = outputStream -> {

            try (var inputStream =
                         s3StorageService.downloadFile(key)) {

                inputStream.transferTo(outputStream);
                outputStream.flush();
            }
        };

        return ResponseEntity.ok()
                .contentType(MediaType.APPLICATION_OCTET_STREAM)
                .header(
                        HttpHeaders.CONTENT_DISPOSITION,
                        ContentDisposition.attachment()
                                .filename(filename)
                                .build()
                                .toString()
                )
                .body(responseBody);
    }

    @DeleteMapping("/delete")
    public ResponseEntity<String> deleteFile(
            @RequestParam String key) {

        validateKey(key);

        s3StorageService.deleteFile(key);

        return ResponseEntity.ok(
                "File deleted successfully from S3. Key: " + key
        );
    }

    private void validateKey(String key) {

        if (key == null || key.isBlank()
                || !key.startsWith("uploads/")
                || key.contains("..")) {

            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "Invalid S3 file key."
            );
        }
    }
}
