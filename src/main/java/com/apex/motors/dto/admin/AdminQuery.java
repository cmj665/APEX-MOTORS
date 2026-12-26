package com.apex.motors.dto.admin;

import java.time.LocalDate;
import java.util.Set;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;

public record AdminQuery(String q, String status, Long brandId, Long parentId, Long categoryId,
                         Long userId, Long carId, LocalDate from, LocalDate to, Integer page, String stock) {
    public AdminQuery {
        q = q == null ? "" : q.strip();
        status = status == null ? "" : status;
        stock = stock == null ? "" : stock;
        page = page == null ? 1 : page;
        if (page < 1 || page > 100000 || q.length() > 100 || from != null && to != null && from.isAfter(to)
                || to != null && to.getYear() > 9998 || !Set.of("", "LOW", "EMPTY").contains(stock)) {
            throw new IllegalArgumentException();
        }
    }

    public <T> Page<T> pagination(String... allowed) {
        if (!status.isEmpty() && !Set.of(allowed).contains(status)) throw new IllegalArgumentException();
        return new Page<>(page, 10);
    }

    public String keyword() {
        return "%" + q.replace("!", "!!").replace("%", "!%").replace("_", "!_") + "%";
    }
}
