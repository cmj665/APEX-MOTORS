package com.apex.motors.vo;

import java.util.List;

public record Comparison(List<Column> columns, List<Row> rows) {
    public record Column(long id, CarView car) {}
    public record Row(String label, List<String> values) {}
}
