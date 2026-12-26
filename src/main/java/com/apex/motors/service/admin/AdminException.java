package com.apex.motors.service.admin;

import org.springframework.http.HttpStatus;

public class AdminException extends RuntimeException {
    public final HttpStatus status;

    public AdminException(HttpStatus status, String message) {
        super(message);
        this.status = status;
    }

    public static void require(boolean condition, String message) {
        if (!condition) throw new AdminException(HttpStatus.BAD_REQUEST, message);
    }

    public static void check(boolean condition, String message) {
        if (!condition) throw new AdminException(HttpStatus.CONFLICT, message);
    }

    public static <T> T found(T value) {
        if (value == null) throw new AdminException(HttpStatus.NOT_FOUND, "记录不存在");
        return value;
    }
}
