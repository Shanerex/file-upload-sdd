package com.example.file_upload_sdd.exception;

/**
 * Thrown when an uploaded file exceeds the maximum permitted size of 10 MB.
 * Mapped to HTTP 413 (Content Too Large) by {@link GlobalExceptionHandler}.
 */
public class FileSizeExceededException extends RuntimeException {
    public FileSizeExceededException(String message) {
        super(message);
    }
}
