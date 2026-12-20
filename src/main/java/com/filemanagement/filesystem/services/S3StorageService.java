package com.filemanagement.filesystem.services;



import java.io.InputStream;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;

import software.amazon.awssdk.core.ResponseInputStream;
import software.amazon.awssdk.core.sync.RequestBody;
import software.amazon.awssdk.services.s3.S3Client;
import software.amazon.awssdk.services.s3.model.DeleteObjectRequest;
import software.amazon.awssdk.services.s3.model.GetObjectRequest;
import software.amazon.awssdk.services.s3.model.GetObjectResponse;
import software.amazon.awssdk.services.s3.model.PutObjectRequest;
import software.amazon.awssdk.services.s3.model.S3Exception;

@Service
public class S3StorageService {

    private final S3Client s3Client;
    private final String bucketName;

    public S3StorageService(
            S3Client s3Client,
            @Value("${aws.s3.bucket-name}") String bucketName) {

        this.s3Client = s3Client;
        this.bucketName = bucketName;
    }

    public void uploadFile(
            String key,
            InputStream inputStream,
            long fileSize,
            String contentType) {

        validateKey(key);

        if (inputStream == null || fileSize <= 0) {
            throw new IllegalArgumentException(
                    "Invalid file input or file size.");
        }

        String resolvedContentType =
                (contentType == null || contentType.isBlank())
                        ? "application/octet-stream"
                        : contentType;

        PutObjectRequest request = PutObjectRequest.builder()
                .bucket(bucketName)
                .key(key)
                .contentType(resolvedContentType)
                .build();

        try {
            s3Client.putObject(
                    request,
                    RequestBody.fromInputStream(inputStream, fileSize)
            );

        } catch (S3Exception ex) {
            throw new RuntimeException(
                    "Failed to upload file to S3.", ex);
        }
    }

    public ResponseInputStream<GetObjectResponse> downloadFile(
            String key) {

        validateKey(key);

        GetObjectRequest request = GetObjectRequest.builder()
                .bucket(bucketName)
                .key(key)
                .build();

        try {
            return s3Client.getObject(request);

        } catch (S3Exception ex) {
            throw new RuntimeException(
                    "Failed to download file from S3.", ex);
        }
    }

    public void deleteFile(String key) {

        validateKey(key);

        DeleteObjectRequest request = DeleteObjectRequest.builder()
                .bucket(bucketName)
                .key(key)
                .build();

        try {
            s3Client.deleteObject(request);

        } catch (S3Exception ex) {
            throw new RuntimeException(
                    "Failed to delete file from S3.", ex);
        }
    }

    private void validateKey(String key) {

        if (key == null
                || key.isBlank()
                || !key.startsWith("uploads/")
                || key.contains("..")) {

            throw new IllegalArgumentException(
                    "Invalid S3 object key.");
        }
    }
}
