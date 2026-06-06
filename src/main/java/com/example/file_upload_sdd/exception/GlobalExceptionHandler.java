package com.example.file_upload_sdd.exception;

import com.example.file_upload_sdd.model.ErrorResponse;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;
import org.springframework.web.multipart.MaxUploadSizeExceededException;
import org.springframework.web.multipart.support.MissingServletRequestPartException;

import java.time.Instant;

/**
 * Centralised exception-to-HTTP mapping for all five file-management features.
 * Each handler returns a uniform {@link ErrorResponse} envelope
 * ({@code { status, message, timestamp }}) with the appropriate HTTP status code.
 * GCS errors are logged at ERROR level before the response is built.
 */
@RestControllerAdvice
public class GlobalExceptionHandler {

    private static final Logger log = LoggerFactory.getLogger(GlobalExceptionHandler.class);

    /**
     * Handles {@link MissingFileException}: the multipart {@code file} part was absent,
     * empty, or had a blank filename.
     *
     * @param ex the exception carrying the descriptive message
     * @return HTTP 400 with an {@link ErrorResponse} body
     */
    @ExceptionHandler(MissingFileException.class)
    public ResponseEntity<ErrorResponse> handleMissingFile(MissingFileException ex) {
        return ResponseEntity.status(400).body(ErrorResponse.builder()
                .status(400)
                .message(ex.getMessage())
                .timestamp(Instant.now().toString())
                .build());
    }

    /**
     * Handles Spring's {@link MissingServletRequestPartException}, thrown when the multipart
     * {@code file} part is absent from the request entirely (before controller code is reached).
     *
     * @param ex the Spring exception for the missing part
     * @return HTTP 400 with a fixed {@link ErrorResponse} message
     */
    @ExceptionHandler(MissingServletRequestPartException.class)
    public ResponseEntity<ErrorResponse> handleMissingRequestPart(MissingServletRequestPartException ex) {
        return ResponseEntity.status(400).body(ErrorResponse.builder()
                .status(400)
                .message("Required part 'file' is missing or has an empty filename.")
                .timestamp(Instant.now().toString())
                .build());
    }

    /**
     * Handles {@link FileSizeExceededException}: the uploaded file exceeded the 10 MB limit
     * enforced by the service layer.
     *
     * @param ex the exception carrying the descriptive message
     * @return HTTP 413 with an {@link ErrorResponse} body
     */
    @ExceptionHandler(FileSizeExceededException.class)
    public ResponseEntity<ErrorResponse> handleFileSizeTooLarge(FileSizeExceededException ex) {
        return ResponseEntity.status(413).body(ErrorResponse.builder()
                .status(413)
                .message(ex.getMessage())
                .timestamp(Instant.now().toString())
                .build());
    }

    /**
     * Handles Spring's {@link MaxUploadSizeExceededException}, thrown by the multipart
     * resolver when the request size exceeds {@code spring.servlet.multipart.max-request-size}
     * (10 MB) before the controller is reached.
     *
     * @param ex the Spring multipart size exception
     * @return HTTP 413 with a fixed {@link ErrorResponse} message
     */
    @ExceptionHandler(MaxUploadSizeExceededException.class)
    public ResponseEntity<ErrorResponse> handleSpringMultipartLimit(MaxUploadSizeExceededException ex) {
        return ResponseEntity.status(413).body(ErrorResponse.builder()
                .status(413)
                .message("File size exceeds the maximum allowed limit of 10 MB.")
                .timestamp(Instant.now().toString())
                .build());
    }

    /**
     * Handles {@link UnsupportedMediaTypeException}: the uploaded file's MIME type is not
     * in the accepted allowlist.
     *
     * @param ex the exception carrying the descriptive message (including the rejected type)
     * @return HTTP 415 with an {@link ErrorResponse} body
     */
    @ExceptionHandler(UnsupportedMediaTypeException.class)
    public ResponseEntity<ErrorResponse> handleUnsupportedType(UnsupportedMediaTypeException ex) {
        return ResponseEntity.status(415).body(ErrorResponse.builder()
                .status(415)
                .message(ex.getMessage())
                .timestamp(Instant.now().toString())
                .build());
    }

    /**
     * Handles {@link GcsOperationException}: a GCS SDK call (collision check or upload) failed.
     * The root cause is logged at ERROR level; a generic message is returned to the client.
     *
     * @param ex the exception wrapping the original GCS {@link Throwable} cause
     * @return HTTP 500 with a generic {@link ErrorResponse} message
     */
    @ExceptionHandler(GcsOperationException.class)
    public ResponseEntity<ErrorResponse> handleGcsError(GcsOperationException ex) {
        log.error("GCS storage operation failed", ex.getCause());
        return ResponseEntity.status(500).body(ErrorResponse.builder()
                .status(500)
                .message("Storage operation failed. Please try again later.")
                .timestamp(Instant.now().toString())
                .build());
    }

    /**
     * Catch-all handler for any unrecognised exception not covered by a more specific handler.
     * The exception is logged at ERROR level; a generic message is returned to the client.
     *
     * @param ex the unhandled exception
     * @return HTTP 500 with a generic {@link ErrorResponse} message
     */
    @ExceptionHandler(Exception.class)
    public ResponseEntity<ErrorResponse> handleGeneral(Exception ex) {
        log.error("Unexpected error", ex);
        return ResponseEntity.status(500).body(ErrorResponse.builder()
                .status(500)
                .message("An unexpected error occurred. Please try again later.")
                .timestamp(Instant.now().toString())
                .build());
    }
}
