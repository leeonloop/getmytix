package com.getmytix.common;

import org.springframework.http.HttpStatus;

/**
 * Expected, user-facing failures (seat already locked, duplicate email...).
 * WHY a dedicated type: services throw this with the HTTP status they mean, and
 * GlobalExceptionHandler turns it into an ApiError. Real bugs (NullPointer etc.)
 * are NOT this type, so they surface as 500s and get noticed instead of being
 * disguised as polite 400s.
 */
public class BusinessException extends RuntimeException {
    private final HttpStatus status;

    public BusinessException(HttpStatus status, String message) {
        super(message);
        this.status = status;
    }

    public static BusinessException badRequest(String message) {
        return new BusinessException(HttpStatus.BAD_REQUEST, message);
    }

    public static BusinessException conflict(String message) {
        return new BusinessException(HttpStatus.CONFLICT, message);
    }

    public static BusinessException forbidden(String message) {
        return new BusinessException(HttpStatus.FORBIDDEN, message);
    }

    public HttpStatus getStatus() {
        return status;
    }
}
