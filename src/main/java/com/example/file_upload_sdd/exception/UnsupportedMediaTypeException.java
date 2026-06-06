package com.example.file_upload_sdd.exception;

/**
 * Thrown when the uploaded file's MIME type is not in the accepted allowlist
 * (image/jpeg, image/png, image/gif, image/webp, application/pdf, text/plain, text/csv).
 * Mapped to HTTP 415 (Unsupported Media Type) by {@link GlobalExceptionHandler}.
 */
public class UnsupportedMediaTypeException extends RuntimeException {
    public UnsupportedMediaTypeException(String message) {
        super(message);
    }
}
