package com.apex.motors.vo;

import java.util.List;
import java.math.BigDecimal;
public record HomeView(List<Card> cards, List<String> brands, List<Card> latest, List<CarView.Option> categories, long page, long pages) {
    public record Card(long id, String brand, String name, String image, BigDecimal priceWan, int stock) {}
}
