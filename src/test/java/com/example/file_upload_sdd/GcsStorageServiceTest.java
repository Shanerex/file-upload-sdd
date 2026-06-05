package com.example.file_upload_sdd;

import com.example.file_upload_sdd.model.GcsProperties;
import com.example.file_upload_sdd.model.UploadResponse;
import com.example.file_upload_sdd.service.GcsStorageService;
import com.google.cloud.storage.Blob;
import com.google.cloud.storage.BlobInfo;
import com.google.cloud.storage.Storage;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.mock.web.MockMultipartFile;
import org.springframework.test.util.ReflectionTestUtils;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

/**
 * Unit tests for {@link GcsStorageService#uploadFile(MultipartFile)}.
 * No Spring context is loaded; the GCS {@link Storage} client is injected via
 * {@link ReflectionTestUtils} to avoid triggering {@code @PostConstruct} and real GCS calls.
 * Covers the two collision-detection branches: no-collision (original filename kept) and
 * collision (UUID suffix inserted before the file extension).
 */
@ExtendWith(MockitoExtension.class)
class GcsStorageServiceTest {

    @Mock
    private GcsProperties gcsProperties;

    @Mock
    private Storage storage;

    @Mock
    private Blob existingBlob;

    private GcsStorageService gcsStorageService;

    private static final String BUCKET = "test-bucket";

    @BeforeEach
    void setUp() {
        // Manually construct the service (no Spring context → @PostConstruct is not called)
        gcsStorageService = new GcsStorageService(gcsProperties);
        // Inject the mock Storage instance via reflection (field is private)
        ReflectionTestUtils.setField(gcsStorageService, "storage", storage);
        // Stub bucket name used inside uploadFile()
        when(gcsProperties.getBucketName()).thenReturn(BUCKET);
    }

    /** No collision: storage.get() returns null; the original filename is used as the GCS object name. */
    @Test
    void uploadFile_noCollision_usesOriginalFilename() throws Exception {
        // storage.get() returns null → no existing object → original filename used
        when(storage.get(eq(BUCKET), eq("report.pdf"))).thenReturn(null);
        when(storage.create(any(BlobInfo.class), any(byte[].class))).thenReturn(existingBlob);

        MockMultipartFile file = new MockMultipartFile(
                "file",
                "report.pdf",
                "application/pdf",
                "pdf-content".getBytes()
        );

        UploadResponse response = gcsStorageService.uploadFile(file);

        assertThat(response.getObjectName()).isEqualTo("report.pdf");

        ArgumentCaptor<BlobInfo> blobInfoCaptor = ArgumentCaptor.forClass(BlobInfo.class);
        verify(storage).create(blobInfoCaptor.capture(), any(byte[].class));
        assertThat(blobInfoCaptor.getValue().getName()).isEqualTo("report.pdf");
    }

    /** Collision: storage.get() returns a non-null Blob; a UUID suffix (8 hex chars) is inserted before the extension. */
    @Test
    void uploadFile_collision_insertsuuidSuffixBeforeExtension() throws Exception {
        // storage.get() returns a non-null Blob → collision → UUID suffix applied
        when(storage.get(eq(BUCKET), eq("report.pdf"))).thenReturn(existingBlob);
        when(storage.create(any(BlobInfo.class), any(byte[].class))).thenReturn(existingBlob);

        MockMultipartFile file = new MockMultipartFile(
                "file",
                "report.pdf",
                "application/pdf",
                "pdf-content".getBytes()
        );

        UploadResponse response = gcsStorageService.uploadFile(file);

        // objectName must match pattern: report-<8 hex chars>.pdf
        assertThat(response.getObjectName()).matches("report-[0-9a-f]{8}\\.pdf");

        ArgumentCaptor<BlobInfo> blobInfoCaptor = ArgumentCaptor.forClass(BlobInfo.class);
        verify(storage).create(blobInfoCaptor.capture(), any(byte[].class));
        assertThat(blobInfoCaptor.getValue().getName()).matches("report-[0-9a-f]{8}\\.pdf");
    }
}
