package com.apex.motors.dto;

import java.nio.charset.StandardCharsets;

public record LoginForm(String username, String password) {
    public boolean valid() {
        return !username.isBlank() && username.length() <= 50
            && !password.isEmpty() && password.getBytes(StandardCharsets.UTF_8).length <= 72;
    }

    @Override
    public String toString() {
        return "LoginForm[redacted]";
    }
}
