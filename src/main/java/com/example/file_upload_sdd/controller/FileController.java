package com.example.file_upload_sdd.controller;

import com.example.file_upload_sdd.exception.MissingFileException;
import com.example.file_upload_sdd.model.UploadResponse;
import com.example.file_upload_sdd.service.GcsStorageService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.util.StringUtils;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.multipart.MultipartFile;

/**
 * REST controller exposing file-management endpoints under {@code /api/v1/files}.
 * Handles HTTP request validation (presence and filename of the multipart part) and
 * delegates all business logic and GCS interaction to {@link GcsStorageService}.
 */
@RestController
@RequestMapping("/api/v1/files")
@RequiredArgsConstructor
public class FileController {

    private final GcsStorageService gcsStorageService;

    /**
     * Accepts a multipart file upload and stores it in GCS via {@link GcsStorageService}.
     *
     * @param file the multipart part named {@code file}; must not be null, empty, or have a blank filename
     * @return HTTP 201 with an {@link UploadResponse} body containing object name, public URL,
     *         content type, size, and upload timestamp
     * @throws MissingFileException if {@code file} is null, empty, or has no filename
     */
    @Operation(
            summary = "Upload a file",
            description = "Uploads a single file to GCS. Max 10 MB. Accepted types: image/jpeg, image/png, image/gif, image/webp, application/pdf, text/plain, text/csv."
    )
    @ApiResponse(responseCode = "201", description = "File uploaded successfully")
    @ApiResponse(responseCode = "400", description = "Missing or empty file field")
    @ApiResponse(responseCode = "413", description = "File exceeds 10 MB limit")
    @ApiResponse(responseCode = "415", description = "Unsupported MIME type")
    @ApiResponse(responseCode = "500", description = "GCS storage error")
    @PostMapping
    public ResponseEntity<UploadResponse> uploadFile(@RequestParam("file") MultipartFile file) {
        if (file == null || file.isEmpty() || !StringUtils.hasText(file.getOriginalFilename())) {
            throw new MissingFileException("Required part 'file' is missing or has an empty filename.");
        }
        UploadResponse response = gcsStorageService.uploadFile(file);
        return ResponseEntity.status(201).body(response);
    }
}
