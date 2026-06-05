package com.example.file_upload_sdd.service;

import com.example.file_upload_sdd.exception.FileSizeExceededException;
import com.example.file_upload_sdd.exception.GcsOperationException;
import com.example.file_upload_sdd.exception.MissingFileException;
import com.example.file_upload_sdd.exception.UnsupportedMediaTypeException;
import com.example.file_upload_sdd.model.GcsProperties;
import com.example.file_upload_sdd.model.UploadResponse;
import com.google.auth.oauth2.ServiceAccountCredentials;
import com.google.cloud.storage.BlobInfo;
import com.google.cloud.storage.Storage;
import com.google.cloud.storage.StorageException;
import com.google.cloud.storage.StorageOptions;
import jakarta.annotation.PostConstruct;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.util.StringUtils;
import org.springframework.web.multipart.MultipartFile;

import java.io.FileInputStream;
import java.io.IOException;
import java.time.Instant;
import java.util.Set;
import java.util.UUID;

/**
 * Service layer encapsulating all Google Cloud Storage (GCS) operations for the
 * file-upload-sdd application. This is the only class permitted to import GCS SDK types.
 *
 * <p>On startup, {@link #initStorageClient()} builds a {@link Storage} client using either
 * an explicit service-account JSON file (when {@code gcs.credentials-path} is set) or
 * Application Default Credentials (ADC). All five features (upload, list, download,
 * delete, metadata) add their GCS logic here as additional methods.</p>
 */
@Service
@RequiredArgsConstructor
public class GcsStorageService {

    private static final Set<String> ALLOWED_MIME_TYPES = Set.of(
            "image/jpeg",
            "image/png",
            "image/gif",
            "image/webp",
            "application/pdf",
            "text/plain",
            "text/csv"
    );

    private static final long MAX_FILE_SIZE_BYTES = 10L * 1024 * 1024;

    private final GcsProperties gcsProperties;

    private Storage storage;

    /**
     * Initialises the GCS {@link Storage} client after the Spring bean is constructed.
     * If {@code gcs.bucket-name} is blank the method returns early (allows the application
     * context to load in test environments without a configured bucket).
     * If {@code gcs.credentials-path} is set, a {@link ServiceAccountCredentials} client is
     * built; otherwise Application Default Credentials are used.
     *
     * @throws IllegalStateException if the credentials file cannot be read
     */
    @PostConstruct
    void initStorageClient() {
        String bucketName = gcsProperties.getBucketName();
        String credentialsPath = gcsProperties.getCredentialsPath();

        if (!StringUtils.hasText(bucketName)) {
            // Allow context to load without a configured bucket (e.g. tests).
            // GCS operations will fail at runtime if bucketName is blank.
            return;
        }

        try {
            if (StringUtils.hasText(credentialsPath)) {
                storage = StorageOptions.newBuilder()
                        .setCredentials(ServiceAccountCredentials.fromStream(new FileInputStream(credentialsPath)))
                        .build()
                        .getService();
            } else {
                storage = StorageOptions.getDefaultInstance().getService();
            }
        } catch (IOException e) {
            throw new IllegalStateException("Failed to initialise GCS storage client", e);
        }
    }

    /**
     * Validates and uploads a multipart file to the configured GCS bucket.
     *
     * <p>Validation steps (in order):
     * <ol>
     *   <li>MIME type must be in the allowed set (charset parameter is stripped before checking)</li>
     *   <li>File size must not exceed 10 MB</li>
     *   <li>Sanitised filename must not be blank after stripping path separators</li>
     *   <li>Collision check: if an object with the same name already exists, a UUID suffix
     *       (first 8 hex chars) is inserted before the file extension</li>
     * </ol>
     *
     * @param file the multipart file to upload; must carry a valid MIME type and original filename
     * @return an {@link UploadResponse} with the final object name, public URL, content type,
     *         file size in bytes, and upload timestamp
     * @throws UnsupportedMediaTypeException if the file's MIME type is not in the allowlist
     * @throws FileSizeExceededException     if the file exceeds 10 MB
     * @throws MissingFileException          if the sanitised filename is blank
     * @throws GcsOperationException         if any GCS SDK call (collision check or upload) fails
     */
    public UploadResponse uploadFile(MultipartFile file) {
        // 1. Validate MIME type — strip charset parameter before checking
        String rawContentType = file.getContentType();
        String contentType = rawContentType != null ? rawContentType.split(";")[0].trim() : null;
        if (contentType == null || !ALLOWED_MIME_TYPES.contains(contentType)) {
            throw new UnsupportedMediaTypeException(
                    String.format("Unsupported media type '%s'. Allowed types: image/jpeg, image/png, image/gif, image/webp, application/pdf, text/plain, text/csv.",
                            contentType));
        }

        // 2. Validate file size
        if (file.getSize() > MAX_FILE_SIZE_BYTES) {
            throw new FileSizeExceededException("File size exceeds the maximum allowed limit of 10 MB.");
        }

        // 3. Sanitise filename — strip path separators
        String originalFilename = file.getOriginalFilename();
        String sanitised = originalFilename != null
                ? originalFilename.replace("/", "").replace("\\", "")
                : "";
        if (!StringUtils.hasText(sanitised)) {
            throw new MissingFileException("Required part 'file' is missing or has an empty filename.");
        }

        // 4. Collision check — apply UUID suffix if object already exists
        String objectName = sanitised;
        String bucketName = gcsProperties.getBucketName();
        try {
            if (storage.get(bucketName, objectName) != null) {
                String uuid8 = UUID.randomUUID().toString().replace("-", "").substring(0, 8);
                int dotIndex = sanitised.lastIndexOf('.');
                if (dotIndex > 0) {
                    String basename = sanitised.substring(0, dotIndex);
                    String extension = sanitised.substring(dotIndex);
                    objectName = basename + "-" + uuid8 + extension;
                } else {
                    objectName = sanitised + "-" + uuid8;
                }
            }
        } catch (StorageException e) {
            throw new GcsOperationException("GCS operation failed during collision check.", e);
        }

        // 5. Upload to GCS
        try {
            BlobInfo blobInfo = BlobInfo.newBuilder(bucketName, objectName)
                    .setContentType(contentType)
                    .build();
            storage.create(blobInfo, file.getBytes());
        } catch (StorageException e) {
            throw new GcsOperationException("GCS upload operation failed.", e);
        } catch (IOException e) {
            throw new GcsOperationException("Failed to read file bytes for upload.", e);
        }

        // 6. Build and return response
        String publicUrl = "https://storage.googleapis.com/" + bucketName + "/" + objectName;
        return UploadResponse.builder()
                .objectName(objectName)
                .publicUrl(publicUrl)
                .contentType(contentType)
                .sizeBytes(file.getSize())
                .uploadedAt(Instant.now().toString())
                .build();
    }
}
