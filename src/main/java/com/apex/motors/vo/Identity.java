package com.apex.motors.vo;

public record Identity(long id, String role) {
    public boolean admin() {
        return "ADMIN".equals(role);
    }
}
