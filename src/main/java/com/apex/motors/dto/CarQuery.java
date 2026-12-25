package com.apex.motors.dto;

import java.math.BigDecimal;

public record CarQuery(String q, Long brandId, Long parentId, Long categoryId, String powerType,
                       BigDecimal minPrice, BigDecimal maxPrice, String sort, Integer page, Integer size) {
    public CarQuery {
        q = q == null ? "" : q.strip();
        powerType = powerType == null ? "" : powerType;
        sort = sort == null || sort.isBlank() ? "default" : sort;
        page = page == null ? 1 : page;
        size = size == null ? 6 : size;
        if (page < 1 || size < 1 || size > 48 || q.length() > 100
                || (minPrice != null && minPrice.signum() < 0)
                || (maxPrice != null && maxPrice.signum() < 0)
                || (minPrice != null && maxPrice != null && minPrice.compareTo(maxPrice) > 0)) {
            throw new IllegalArgumentException();
        }
    }
}
