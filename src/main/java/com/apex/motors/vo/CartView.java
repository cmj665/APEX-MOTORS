package com.apex.motors.vo;

import java.math.BigDecimal;
import java.util.List;

public record CartView(List<Line> lines, BigDecimal total) {
    public CartView eligible() {
        return of(lines.stream().filter(line -> line.warning() == null).toList());
    }

    public static CartView of(List<Line> lines) {
        return new CartView(lines, lines.stream().map(Line::subtotal).reduce(BigDecimal.ZERO, BigDecimal::add));
    }

    public record Line(long id, long carId, String name, String cover, BigDecimal price,
                       int stock, int quantity, int version, boolean available, String warning, BigDecimal subtotal) {}
}
