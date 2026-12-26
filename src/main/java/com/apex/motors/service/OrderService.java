package com.apex.motors.service;

import com.apex.motors.dto.CheckoutForm;
import com.apex.motors.entity.*;
import com.apex.motors.mapper.*;
import com.apex.motors.vo.*;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.time.ZoneId;
import java.time.temporal.ChronoUnit;
import java.util.*;
import static org.springframework.http.HttpStatus.*;

@Service
public class OrderService {
    private final CartService cart;
    private final GarageItemMapper garage;
    private final OrderMapper orders;
    private final StockMapper stock;

    public OrderService(CartService cart, GarageItemMapper garage, OrderMapper orders, StockMapper stock) {
        this.cart = cart;
        this.garage = garage;
        this.orders = orders;
        this.stock = stock;
    }

    public Checkout checkout(long userId) {
        var view = cart.view(userId);
        if (view.lines().isEmpty()) throw new ShoppingException(CONFLICT, "购车清单为空");
        if (view.lines().stream().anyMatch(line -> line.warning() != null)) {
            throw new ShoppingException(CONFLICT, "请先处理下架或库存不足的车型");
        }
        return new Checkout(userId, number("SO"), view);
    }

    @Transactional
    public String create(long userId, Checkout confirmation, CheckoutForm form) {
        if (confirmation == null || confirmation.userId() != userId || !confirmation.token().equals(form.token())) {
            throw new ShoppingException(CONFLICT, "确认已失效，请重新结算");
        }
        String name = required(form.contactName(), 50, "联系人");
        String phone = required(form.contactPhone(), 20, "联系电话");
        if (!phone.matches("[0-9+() -]+") || phone.replaceAll("[^0-9]", "").length() < 7) {
            throw new ShoppingException(BAD_REQUEST, "请输入有效联系电话，至少 7 位数字");
        }
        String note = form.purchaseNote() == null ? "" : form.purchaseNote().strip();
        if (note.length() > 500) throw new ShoppingException(BAD_REQUEST, "购车说明最多 500 个字符");

        if (garage.lockOwner(userId) == null) throw new ShoppingException(FORBIDDEN, "账号不可用");
        // 确认令牌同时是订单唯一编号。并发重试在用户行锁之后检查已提交的订单。
        if (orders.find(userId, confirmation.token()) != null) throw new ShoppingException(CONFLICT, "订单已提交");
        var entries = garage.items(userId).stream().sorted(Comparator.comparingLong(GarageItem::carId)).toList();
        if (entries.isEmpty() || entries.size() > 5 || entries.size() != confirmation.cart().lines().size()) {
            throw changed();
        }
        var snapshots = new ArrayList<OrderItem>();
        for (var entry : entries) {
            var vehicle = stock.lockVisible(entry.carId());
            if (vehicle == null) throw new ShoppingException(CONFLICT, "车型已下架，请重新确认清单");
            if (entry.quantity() < 1 || entry.quantity() > 3 || vehicle.stock() < entry.quantity()) {
                throw new ShoppingException(CONFLICT, "库存不足或数量无效，请重新确认清单");
            }
            var line = confirmation.cart().lines().stream().filter(l -> l.id() == entry.id()).findFirst()
                .orElseThrow(this::changed);
            if (line.version() != entry.version() || line.quantity() != entry.quantity()
                    || line.carId() != entry.carId() || line.price().compareTo(vehicle.price()) != 0
                    || line.stock() != vehicle.stock() || !line.name().equals(vehicle.name())
                    || !Objects.equals(line.cover(), vehicle.cover())) throw changed();
            snapshots.add(new OrderItem(vehicle.id(), vehicle.sku(), vehicle.brand(), vehicle.name(),
                vehicle.cover(), vehicle.price(), entry.quantity(), vehicle.price().multiply(BigDecimal.valueOf(entry.quantity()))));
        }
        var total = snapshots.stream().map(OrderItem::lineAmount).reduce(BigDecimal.ZERO, BigDecimal::add);
        if (total.compareTo(new BigDecimal("999999999999.99")) > 0) {
            throw new ShoppingException(BAD_REQUEST, "订单金额超出可处理范围");
        }
        String number = confirmation.token();
        orders.insert(new SalesOrder(0, number, userId, "PENDING_PAYMENT", total, name, phone,
            note, now(), null, null, null));
        long orderId = orders.find(userId, number).id();
        for (var item : snapshots) {
            orders.insertItem(orderId, item);
            if (stock.deduct(item.carId(), item.quantity()) != 1) throw changed();
            stock.log(item.carId(), -item.quantity(), "ORDER_DEDUCT", number);
        }
        for (var entry : entries) {
            if (garage.remove(entry) != 1) throw changed();
        }
        return number;
    }

    public List<SalesOrder> history(long userId, SalesOrder.Status status) {
        return orders.history(userId, status == null ? null : status.name());
    }

    @Transactional(readOnly = true)
    public OrderView detail(long userId, String number) {
        var order = owned(orders.find(userId, number));
        return new OrderView(order, orders.items(order.id()), orders.payment(order.id()));
    }

    public SalesOrder pending(long userId, String number) {
        return requirePending(owned(orders.find(userId, number)));
    }

    @Transactional
    public void pay(long userId, String number, boolean success) {
        var order = requirePending(owned(orders.lock(userId, number)));
        if (!success) return;
        var time = now();
        if (orders.markPaid(order.id(), userId, time) != 1) throw changed();
        orders.insertPayment(order.id(), new Payment(number("PAY"), order.totalAmount(), time));
    }

    @Transactional
    public void cancel(long userId, String number) {
        var order = requirePending(owned(orders.lock(userId, number)));
        if (orders.cancel(order.id(), userId, now()) != 1) throw changed();
        for (var item : orders.items(order.id())) {
            if (stock.restore(item.carId(), item.quantity()) != 1) {
                throw new ShoppingException(CONFLICT, "库存恢复失败，订单未取消");
            }
            stock.log(item.carId(), item.quantity(), "ORDER_CANCEL_RESTORE", number);
        }
    }

    private SalesOrder owned(SalesOrder order) {
        if (order == null) throw new ShoppingException(NOT_FOUND, "订单不存在");
        return order;
    }

    private SalesOrder requirePending(SalesOrder order) {
        if (!order.pending()) throw new ShoppingException(CONFLICT, "仅待支付订单可执行此操作");
        return order;
    }

    private ShoppingException changed() {
        return new ShoppingException(CONFLICT, "清单、价格或库存已变化，请重新确认");
    }

    private String required(String value, int max, String label) {
        if (value == null || value.isBlank() || value.strip().length() > max) {
            throw new ShoppingException(BAD_REQUEST, label + "不能为空，最多 " + max + " 个字符");
        }
        return value.strip();
    }

    private String number(String prefix) {
        return prefix + UUID.randomUUID().toString().replace("-", "");
    }

    private LocalDateTime now() {
        return LocalDateTime.now(ZoneId.of("Asia/Shanghai")).truncatedTo(ChronoUnit.MILLIS);
    }
}
