package com.apex.motors.vo;

import java.time.LocalDateTime;

public record AppointmentView(String appointmentNo, String carName, String storeName,
                              LocalDateTime appointmentTime, String contactName, String contactPhone,
                              String status, String adminRemark, LocalDateTime processedAt) {
    public boolean cancellable() {
        return "PENDING_REVIEW".equals(status);
    }

    public String statusLabel() {
        return switch (status) {
            case "PENDING_REVIEW" -> "待审核";
            case "CONFIRMED" -> "已确认";
            case "REJECTED" -> "已拒绝";
            case "CANCELLED" -> "已取消";
            default -> "未知状态";
        };
    }
}
