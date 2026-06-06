package com.example.file_upload_sdd.exception;

/**
 * Thrown when the multipart {@code file} part is absent, empty, or has a blank filename.
 * Mapped to HTTP 400 (Bad Request) by {@link GlobalExceptionHandler}.
 */
public class MissingFileException extends RuntimeException {
    public MissingFileException(String message) {
        super(message);
    }
}
