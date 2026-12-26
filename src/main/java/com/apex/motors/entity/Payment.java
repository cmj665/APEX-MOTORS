package com.apex.motors.entity;

import java.math.BigDecimal;
import java.time.LocalDateTime;

public record Payment(String paymentNo, BigDecimal amount, LocalDateTime paidAt) {}
