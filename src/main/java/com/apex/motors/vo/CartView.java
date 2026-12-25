package com.apex.motors.vo;

import java.math.BigDecimal;
import java.util.List;

public record CartView(List<Line> lines, BigDecimal total) {
    public record Line(long id, long carId, String name, String cover, BigDecimal price,
                       int stock, int quantity, int version, boolean available, String warning, BigDecimal subtotal) {}
}
