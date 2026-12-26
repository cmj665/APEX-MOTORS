package com.apex.motors.entity;

import java.math.BigDecimal;

public record OrderItem(long carId, String sku, String brand, String name, String cover,
                        BigDecimal unitPrice, int quantity, BigDecimal lineAmount) {}
