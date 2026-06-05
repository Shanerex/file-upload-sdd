package com.example.file_upload_sdd;

import com.example.file_upload_sdd.controller.FileController;
import com.example.file_upload_sdd.exception.FileSizeExceededException;
import com.example.file_upload_sdd.exception.GcsOperationException;
import com.example.file_upload_sdd.exception.UnsupportedMediaTypeException;
import com.example.file_upload_sdd.model.UploadResponse;
import com.example.file_upload_sdd.service.GcsStorageService;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.mock.web.MockMultipartFile;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.multipart;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/**
 * Spring MVC slice tests for {@link FileController}.
 * Uses {@code @WebMvcTest} to load only the web layer; {@link GcsStorageService} is mocked
 * so no real GCS calls are made. Covers the five controller-layer scenarios: happy path (201),
 * missing part (400), bad MIME type (415), oversized file (413), and GCS failure (500).
 */
@WebMvcTest(FileController.class)
class FileUploadControllerTest {

    @Autowired
    private MockMvc mockMvc;

    @MockitoBean
    private GcsStorageService gcsStorageService;

    /** Happy path: a valid JPEG file is uploaded; expects HTTP 201 with the full UploadResponse envelope. */
    @Test
    void uploadValidFile_returns201() throws Exception {
        UploadResponse mockResponse = UploadResponse.builder()
                .objectName("test-image.jpg")
                .publicUrl("https://storage.googleapis.com/test-bucket/test-image.jpg")
                .contentType("image/jpeg")
                .sizeBytes(1024L)
                .uploadedAt("2026-01-31T10:30:45Z")
                .build();

        when(gcsStorageService.uploadFile(any())).thenReturn(mockResponse);

        MockMultipartFile file = new MockMultipartFile(
                "file",
                "test-image.jpg",
                "image/jpeg",
                "fake-image-content".getBytes()
        );

        mockMvc.perform(multipart("/api/v1/files").file(file))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.objectName").value("test-image.jpg"))
                .andExpect(jsonPath("$.publicUrl").value("https://storage.googleapis.com/test-bucket/test-image.jpg"))
                .andExpect(jsonPath("$.contentType").value("image/jpeg"))
                .andExpect(jsonPath("$.sizeBytes").value(1024))
                .andExpect(jsonPath("$.uploadedAt").value("2026-01-31T10:30:45Z"));
    }

    /** Missing part: request sent without a {@code file} part; expects HTTP 400 with error envelope. */
    @Test
    void uploadMissingFilePart_returns400() throws Exception {
        mockMvc.perform(multipart("/api/v1/files"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.status").value(400))
                .andExpect(jsonPath("$.message").isNotEmpty())
                .andExpect(jsonPath("$.timestamp").isNotEmpty());
    }

    /** Unsupported MIME type: service throws UnsupportedMediaTypeException; expects HTTP 415 with error envelope. */
    @Test
    void uploadDisallowedMimeType_returns415() throws Exception {
        when(gcsStorageService.uploadFile(any()))
                .thenThrow(new UnsupportedMediaTypeException(
                        "Unsupported media type 'application/x-msdownload'."));

        MockMultipartFile file = new MockMultipartFile(
                "file",
                "malware.exe",
                "application/x-msdownload",
                "bad-content".getBytes()
        );

        mockMvc.perform(multipart("/api/v1/files").file(file))
                .andExpect(status().isUnsupportedMediaType())
                .andExpect(jsonPath("$.status").value(415))
                .andExpect(jsonPath("$.message").isNotEmpty())
                .andExpect(jsonPath("$.timestamp").isNotEmpty());
    }

    /** Oversized file: service throws FileSizeExceededException; expects HTTP 413 with error envelope. */
    @Test
    void uploadFileTooLarge_returns413() throws Exception {
        when(gcsStorageService.uploadFile(any()))
                .thenThrow(new FileSizeExceededException(
                        "File size exceeds the maximum allowed limit of 10 MB."));

        MockMultipartFile file = new MockMultipartFile(
                "file",
                "bigfile.pdf",
                "application/pdf",
                "some-content".getBytes()
        );

        mockMvc.perform(multipart("/api/v1/files").file(file))
                .andExpect(status().isContentTooLarge())
                .andExpect(jsonPath("$.status").value(413))
                .andExpect(jsonPath("$.message").isNotEmpty())
                .andExpect(jsonPath("$.timestamp").isNotEmpty());
    }

    /** GCS failure: service throws GcsOperationException; expects HTTP 500 with error envelope. */
    @Test
    void uploadGcsFailure_returns500() throws Exception {
        when(gcsStorageService.uploadFile(any()))
                .thenThrow(new GcsOperationException("GCS upload failed.", new RuntimeException("connection refused")));

        MockMultipartFile file = new MockMultipartFile(
                "file",
                "document.pdf",
                "application/pdf",
                "pdf-content".getBytes()
        );

        mockMvc.perform(multipart("/api/v1/files").file(file))
                .andExpect(status().isInternalServerError())
                .andExpect(jsonPath("$.status").value(500))
                .andExpect(jsonPath("$.message").isNotEmpty())
                .andExpect(jsonPath("$.timestamp").isNotEmpty());
    }
}
