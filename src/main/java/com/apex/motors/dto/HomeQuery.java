package com.apex.motors.dto;

public record HomeQuery(int page) {
    public HomeQuery {
        if (page < 1 || page > 10000) throw new IllegalArgumentException("页码须在 1 至 10000 之间");
    }
}
