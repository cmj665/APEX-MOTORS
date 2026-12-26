package com.apex.motors.vo.admin;

import com.apex.motors.entity.*;
import com.apex.motors.vo.OrderView;
import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;

public final class AdminView {
    private AdminView() {}

    public record BrandRow(long id, String code, String name, String country, String logoPath,
                           int sortOrder, String status, long cars) {}
    public record Vehicle(long id, String sku, String name, String brand, String category, BigDecimal price,
                          int stock, String status, int version, boolean recommended) {}
    public record Catalog(List<Brand> brands, List<Category> categories) {}
    public record VehicleDetail(Car car, List<CarImage> images, List<CarSpec> specs) {}
    public record UserRow(long id, String username, String displayName, String role, String status,
                          LocalDateTime createdAt, String phone, String email) {
        public String usernameLabel() {
            return username == null || username.isBlank() ? "未设置用户名" : username;
        }
    }
    public record OrderRow(String number, String username, String status, BigDecimal amount,
                           LocalDateTime createdAt, String cars) {
        public String label() { return SalesOrder.Status.valueOf(status).label; }
    }
    public record OrderDetail(String username, OrderView detail) {}
    public record Booking(String number, String username, String car, LocalDateTime time, String status,
                          String contact, String phone, String store, String remark, LocalDateTime processedAt) {
        public String label() {
            return switch (status) {
                case "PENDING_REVIEW" -> "待审核";
                case "CONFIRMED" -> "已确认";
                case "REJECTED" -> "已拒绝";
                case "CANCELLED" -> "已取消";
                default -> status;
            };
        }
    }
    public record Movement(String car, int changeQty, String changeType, String number, String reason,
                           String operator, Integer beforeQty, Integer afterQty, LocalDateTime time) {}
    public record Counts(long cars, long onSale, long offSale, long users, long orders, long pending,
                         BigDecimal paid, long appointments) {}
    public record Stat(String label, long count, BigDecimal amount) {
        public String statusLabel() { return SalesOrder.Status.valueOf(label).label; }
    }
    public record Dashboard(Counts counts, List<OrderRow> orders, List<Booking> bookings,
                            List<Stat> states, List<Stat> brands, List<Stat> trend, List<Vehicle> alerts) {}
}
