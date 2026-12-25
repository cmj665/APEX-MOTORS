package com.apex.motors.service;

import org.springframework.http.HttpStatus;

public class ShoppingException extends RuntimeException {
    private final HttpStatus status;

    public ShoppingException(HttpStatus status, String message) {
        super(message);
        this.status = status;
    }

    public HttpStatus status() {
        return status;
    }
}
