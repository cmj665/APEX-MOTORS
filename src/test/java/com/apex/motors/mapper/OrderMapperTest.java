package com.apex.motors.mapper;

import com.apex.motors.entity.*;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.transaction.annotation.Transactional;
import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.UUID;
import static org.assertj.core.api.Assertions.*;

@SpringBootTest
@Transactional
class OrderMapperTest {
    @Autowired OrderMapper orders;
    @Autowired StockMapper stock;
    @Autowired JdbcTemplate db;

    @Test
    void snapshotAndPaymentConstraints() {
        String number = UUID.randomUUID().toString();
        var time = LocalDateTime.of(2026, 1, 1, 12, 30);
        var amount = new BigDecimal("25.50");
        orders.insert(new SalesOrder(0, number, 0, "PENDING_PAYMENT", amount, "张三", "13800000000",
            "备注", time, null, null, null));
        var order = orders.lock(0, number);
        assertThat(orders.find(1, number)).isNull();
        var item = new OrderItem(1, "SKU", "品牌", "车型", "cover", new BigDecimal("12.75"), 2, amount);
        orders.insertItem(order.id(), item);
        assertThat(orders.items(order.id())).containsExactly(item);
        assertThat(orders.markPaid(order.id(), 1, time)).isZero();
        assertThat(orders.markPaid(order.id(), 0, time)).isOne();
        assertThat(orders.cancel(order.id(), 0, time)).isZero();
        var payment = new Payment(UUID.randomUUID().toString(), amount, time);
        orders.insertPayment(order.id(), payment);
        assertThat(orders.payment(order.id())).isEqualTo(payment);
        assertThatThrownBy(() -> orders.insertPayment(order.id(), new Payment(UUID.randomUUID().toString(), amount, time)))
            .isInstanceOf(org.springframework.dao.DuplicateKeyException.class);
    }

    @Test
    void stockChangesAndLedger() {
        var vehicle = stock.lockVisible(1);
        assertThat(vehicle.name()).isEqualTo("SF90 Stradale");
        assertThat(vehicle.brand()).isEqualTo("法拉利");
        int version = db.queryForObject("SELECT version FROM car WHERE id=1", Integer.class);
        assertThat(stock.deduct(1, vehicle.stock() + 1)).isZero();
        assertThat(stock.deduct(1, 1)).isOne();
        String number = UUID.randomUUID().toString();
        stock.log(1, -1, "ORDER_DEDUCT", number);
        assertThat(stock.restore(1, 1)).isOne();
        stock.log(1, 1, "ORDER_CANCEL_RESTORE", number);
        assertThat(stock.lockVisible(1).stock()).isEqualTo(vehicle.stock());
        assertThat(db.queryForObject("SELECT version FROM car WHERE id=1", Integer.class)).isEqualTo(version + 2);
        assertThat(db.queryForList("SELECT change_qty FROM stock_log WHERE ref_order_no=? ORDER BY id",
            Integer.class, number)).containsExactly(-1, 1);
    }
}
