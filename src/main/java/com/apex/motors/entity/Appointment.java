package com.apex.motors.entity;

import java.time.LocalDateTime;

public record Appointment(String appointmentNo, long userId, long carId, String storeName,
                          LocalDateTime appointmentTime, String contactName, String contactPhone) {}
