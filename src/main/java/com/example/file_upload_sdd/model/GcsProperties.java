package com.example.file_upload_sdd.model;

import lombok.Data;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.stereotype.Component;

/**
 * Typed configuration properties bound from the {@code gcs.*} namespace in
 * {@code application.properties}. Provides bucket name and optional credentials path
 * to {@link com.example.file_upload_sdd.service.GcsStorageService}.
 */
@Component
@ConfigurationProperties(prefix = "gcs")
@Data
public class GcsProperties {
    private String bucketName;
    private String credentialsPath;
}
