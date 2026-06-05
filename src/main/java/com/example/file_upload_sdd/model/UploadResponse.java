package com.example.file_upload_sdd.model;

import lombok.Builder;
import lombok.Data;

/**
 * Success response body returned on HTTP 201 after a file is successfully uploaded to GCS.
 * Shape: {@code { objectName, publicUrl, contentType, sizeBytes, uploadedAt }} —
 * locked in Feature 001 and must not change.
 */
@Data
@Builder
public class UploadResponse {
    private String objectName;
    private String publicUrl;
    private String contentType;
    private long sizeBytes;
    private String uploadedAt;
}
