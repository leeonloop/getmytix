package com.getmytix.common;

import java.time.Instant;

/**
 * One error shape for the whole platform. WHY: the frontend should never have to
 * guess whether an error is {message}, {error} or plain text - every service
 * returns this exact JSON, so one error handler on the client covers all APIs.
 */
public record ApiError(Instant timestamp, int status, String error, String message, String path) {
    public static ApiError of(int status, String error, String message, String path) {
        return new ApiError(Instant.now(), status, error, message, path);
    }
}
