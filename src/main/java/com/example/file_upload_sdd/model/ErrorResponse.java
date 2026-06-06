package com.example.file_upload_sdd.model;

import lombok.Builder;
import lombok.Data;

/**
 * Uniform error response envelope returned by all five file-management features.
 * Shape: {@code { status, message, timestamp }} — locked in Feature 001 and must not change.
 */
@Data
@Builder
public class ErrorResponse {
    private int status;
    private String message;
    private String timestamp;
}
