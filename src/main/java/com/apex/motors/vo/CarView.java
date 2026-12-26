package com.apex.motors.vo;

import java.math.BigDecimal;
import java.util.List;

public record CarView(long id, String name, String brand, String category, String sku, String horsepower, String cover,
                      String power, BigDecimal price, int stock) {
    public record Option(long id, String name, long parentId) {}
    public record Catalog(List<CarView> cars, List<Option> brands, List<Option> categories, List<String> bodyTypes,
                          long total, long pages, String pageUrl) {}
    public record Photo(String path, String alt, String author, String license, String source) {}
    public record Spec(String label, String value, String remarks) {}
    public record Detail(CarView car, String summary, String description, String brandDescription,
                         List<Photo> photos, List<Spec> specs, List<CarView> related) {}
}
