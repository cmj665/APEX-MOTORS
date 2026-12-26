package com.apex.motors.service.impl.admin;

import com.apex.motors.dto.admin.AdminQuery;
import com.apex.motors.dto.admin.CatalogForms.Adjustment;
import com.apex.motors.mapper.UserMapper;
import com.apex.motors.mapper.admin.*;
import com.apex.motors.service.OrderService;
import com.apex.motors.service.admin.*;
import com.apex.motors.vo.admin.AdminView.*;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import java.time.*;
import java.util.Set;
import static com.apex.motors.service.admin.AdminException.*;

@Service
public class AdminOperationsServiceImpl implements AdminOperationsService {
    private final AdminOperationsMapper operations;
    private final AdminCatalogMapper catalog;
    private final OrderService orders;
    private final UserMapper users;

    public AdminOperationsServiceImpl(AdminOperationsMapper operations, AdminCatalogMapper catalog,
                                      OrderService orders, UserMapper users) {
        this.operations = operations;
        this.catalog = catalog;
        this.orders = orders;
        this.users = users;
    }

    @Transactional(readOnly = true)
    public Dashboard dashboard() {
        return new Dashboard(operations.counts(), operations.recentOrders(), operations.recentBookings(),
            operations.states(), operations.sales(), operations.trend(), operations.alerts());
    }

    public Page<UserRow> users(AdminQuery query) {
        return operations.users(query.pagination("ENABLED", "DISABLED"), query, query.keyword());
    }

    public UserRow user(long id) {
        return found(operations.user(id));
    }

    public void changeUser(long id, String status) {
        require(Set.of("ENABLED", "DISABLED").contains(status), "账号状态无效");
        var account = user(id);
        if (!"CUSTOMER".equals(account.role())) throw new AdminException(org.springframework.http.HttpStatus.FORBIDDEN, "只能管理普通用户");
        check(!account.status().equals(status) && operations.changeUser(id, account.status(), status) == 1,
            "账号状态已变化，请刷新");
    }

    public Page<OrderRow> orders(AdminQuery query) {
        return operations.orders(query.pagination("PENDING_PAYMENT", "PAID", "PROCESSING", "COMPLETED", "CANCELLED", "SETTLED"),
            query, query.keyword());
    }

    @Transactional(readOnly = true)
    public OrderDetail order(String number) {
        long id = found(operations.owner(number));
        return new OrderDetail(user(id).username(), orders.detail(id, number));
    }

    @Transactional
    public void deliver(String number, String target) {
        String expected = switch (target) {
            case "PROCESSING" -> "PAID";
            case "COMPLETED" -> "PROCESSING";
            default -> throw new IllegalArgumentException();
        };
        var order = orders.lockForDelivery(found(operations.owner(number)), number);
        check(expected.equals(order.status()), "当前订单状态不允许此操作");
        check(operations.deliver(order.id(), expected, target, now()) == 1, "订单状态已变化");
    }

    public Page<Booking> bookings(AdminQuery query) {
        return operations.bookings(query.pagination("PENDING_REVIEW", "CONFIRMED", "REJECTED", "CANCELLED"),
            query, query.keyword());
    }

    public Booking booking(String number) {
        return found(operations.booking(number));
    }

    public void review(String number, String target, String remark) {
        require(Set.of("CONFIRMED", "REJECTED").contains(target), "审核结果无效");
        require(remark != null && !remark.isBlank() && remark.strip().length() <= 255, "请填写处理备注，最多 255 字");
        check("PENDING_REVIEW".equals(booking(number).status()) &&
            operations.review(number, target, remark.strip(), now()) == 1, "仅待审核预约可处理");
    }

    public Page<Movement> ledger(AdminQuery query) {
        return operations.ledger(query.pagination(), query, query.keyword());
    }

    @Transactional
    public void adjust(long admin, long id, Adjustment form) {
        var actor = users.active(admin);
        if (actor == null || !actor.admin()) throw new AdminException(org.springframework.http.HttpStatus.FORBIDDEN, "管理员身份无效");
        require(form.change() != 0, "库存变动量不能为零");
        require(form.reason() != null && !form.reason().isBlank() && form.reason().strip().length() <= 200,
            "请填写库存调整原因，最多 200 字");
        var car = found(catalog.lockCar(id));
        long after = (long) car.stock + form.change();
        check(after >= 0 && after <= Integer.MAX_VALUE, "库存不足或超出上限");
        check(operations.adjust(id, form.change()) == 1, "库存调整失败");
        operations.movement(id, form.change(), form.change() > 0 ? "ADMIN_REPLENISH" : "ADMIN_ADJUST",
            admin, form.reason().strip(), car.stock, (int) after);
    }

    private LocalDateTime now() {
        return LocalDateTime.now(ZoneId.of("Asia/Shanghai"));
    }
}
