package com.apex.motors.entity;

import java.math.BigDecimal;
import java.time.LocalDateTime;

public record SalesOrder(long id, String orderNo, long userId, String status, BigDecimal totalAmount,
                         String contactName, String contactPhone, String purchaseNote,
                         LocalDateTime createdAt, LocalDateTime paidAt, LocalDateTime cancelledAt,
                         LocalDateTime completedAt) {
    public boolean pending() {
        return "PENDING_PAYMENT".equals(status);
    }

    public enum Status {
        PENDING_PAYMENT("待支付"), PAID("已支付"), PROCESSING("处理中"),
        COMPLETED("已完成"), CANCELLED("已取消");

        public final String label;

        Status(String label) {
            this.label = label;
        }
    }

    public String statusLabel() {
        return Status.valueOf(status).label;
    }
}
