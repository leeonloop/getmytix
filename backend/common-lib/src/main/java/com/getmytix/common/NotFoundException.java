package com.getmytix.common;

import org.springframework.http.HttpStatus;

/** 404 as its own type so "not found" reads clearly at the throw site. */
public class NotFoundException extends BusinessException {
    public NotFoundException(String message) {
        super(HttpStatus.NOT_FOUND, message);
    }
}
