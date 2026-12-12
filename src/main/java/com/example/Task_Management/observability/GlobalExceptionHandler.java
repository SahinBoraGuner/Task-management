package com.example.Task_Management.observability;

import jakarta.servlet.http.HttpServletRequest;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.HttpStatus;
import org.springframework.http.HttpStatusCode;
import org.springframework.http.ResponseEntity;
import org.springframework.http.converter.HttpMessageNotReadableException;
import org.springframework.web.ErrorResponse;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;

import java.time.Instant;
import java.util.LinkedHashMap;
import java.util.Map;

/**
 * Logs every exception thrown by the existing controllers/services.
 * Status codes stay the same as Spring's default (RuntimeException -> 500),
 * client mistakes (bad JSON, missing parameter, unknown URL) are logged as WARN,
 * server errors as ERROR with the stack trace.
 */
@Slf4j
@RestControllerAdvice
public class GlobalExceptionHandler {

    @ExceptionHandler(Exception.class)
    public ResponseEntity<Map<String, Object>> handle(Exception ex, HttpServletRequest request) {
        HttpStatusCode status = resolveStatus(ex);
        String method = request.getMethod();
        String path = request.getRequestURI();

        if (status.is5xxServerError()) {
            log.error("Request {} {} failed: {}", method, path, ex.getMessage(), ex);
        } else {
            log.warn("Request {} {} rejected ({}): {}", method, path, status.value(), ex.getMessage());
        }

        Map<String, Object> body = new LinkedHashMap<>();
        body.put("timestamp", Instant.now().toString());
        body.put("status", status.value());
        body.put("error", ex.getMessage());
        body.put("path", path);
        return ResponseEntity.status(status).body(body);
    }

    private HttpStatusCode resolveStatus(Exception ex) {
        if (ex instanceof ErrorResponse errorResponse) {
            return errorResponse.getStatusCode();
        }
        if (ex instanceof HttpMessageNotReadableException) {
            return HttpStatus.BAD_REQUEST;
        }
        return HttpStatus.INTERNAL_SERVER_ERROR;
    }
}
