package com.example.file_upload_sdd.exception;

/**
 * Thrown when a Google Cloud Storage SDK operation fails (e.g. collision check, upload).
 * Wraps the original {@link Throwable} cause for logging purposes.
 * Mapped to HTTP 500 by {@link GlobalExceptionHandler}.
 */
public class GcsOperationException extends RuntimeException {
    public GcsOperationException(String message, Throwable cause) {
        super(message, cause);
    }
}
