package com.apex.motors.service;

import com.apex.motors.dto.CheckoutForm;
import com.apex.motors.entity.User;
import com.apex.motors.mapper.*;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.test.context.bean.override.mockito.MockitoSpyBean;
import org.springframework.test.context.transaction.TestTransaction;
import org.springframework.transaction.annotation.Transactional;
import java.util.UUID;
import static org.assertj.core.api.Assertions.*;
import static org.mockito.Mockito.*;

@SpringBootTest
@Transactional
class OrderTransactionTest {
    @Autowired OrderService service;
    @Autowired UserMapper users;
    @Autowired GarageItemMapper garage;
    @Autowired JdbcTemplate db;
    @MockitoSpyBean StockMapper stock;
    @MockitoSpyBean OrderMapper orders;

    private long customer() {
        var user = new User();
        user.username = UUID.randomUUID().toString();
        user.passwordHash = new org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder().encode("test-password");
        users.insert(user);
        garage.insert(user.id, 1);
        garage.insert(user.id, 2);
        return user.id;
    }

    private CheckoutForm form(String token) {
        return new CheckoutForm(token, "李明", "13800000000", "试验");
    }

    @Test
    void failureAfterFirstDeductionRollsBackEntireTransaction() {
        long id = customer();
        var confirmation = service.checkout(id);
        int before = stock.lockVisible(1).stock();
        doThrow(new IllegalStateException("模拟第二条库存流水失败"))
            .when(stock).log(2, -1, "ORDER_DEDUCT", confirmation.token());
        assertThatThrownBy(() -> service.create(id, confirmation, form(confirmation.token())))
            .hasMessageContaining("第二条");
        assertThat(stock.lockVisible(1).stock()).isEqualTo(before - 1);
        assertThat(orders.find(id, confirmation.token())).isNotNull();
        TestTransaction.flagForCommit();
        assertThatThrownBy(TestTransaction::end).isInstanceOf(org.springframework.transaction.UnexpectedRollbackException.class);
        assertThat(stock.lockVisible(1).stock()).isEqualTo(before);
        assertThat(orders.find(id, confirmation.token())).isNull();
        assertThat(db.queryForObject("SELECT COUNT(*) FROM stock_log WHERE ref_order_no=?", Integer.class,
            confirmation.token())).isZero();
    }

    @Test
    void failedPaymentAndCancelledOrderCannotLeavePartialWrites() {
        long id = customer();
        var confirmation = service.checkout(id);
        String number = service.create(id, confirmation, form(confirmation.token()));
        var order = orders.find(id, number);
        doThrow(new IllegalStateException("模拟凭证失败")).when(orders).insertPayment(eq(order.id()), any());
        assertThatThrownBy(() -> service.pay(id, number, true)).hasMessageContaining("凭证失败");
        assertThat(orders.find(id, number).status()).isEqualTo("PAID");
        assertThat(orders.payment(order.id())).isNull();
        TestTransaction.flagForCommit();
        assertThatThrownBy(TestTransaction::end).isInstanceOf(org.springframework.transaction.UnexpectedRollbackException.class);
        assertThat(orders.find(id, number)).isNull();
    }

    @Test
    void changedPriceAndCartRejectStaleConfirmation() {
        long id = customer();
        var confirmation = service.checkout(id);
        db.update("UPDATE car SET price=price+1 WHERE id=1");
        assertThatThrownBy(() -> service.create(id, confirmation, form(confirmation.token()))).hasMessageContaining("变化");
        assertThat(garage.items(id)).hasSize(2);
        assertThat(orders.history(new com.baomidou.mybatisplus.extension.plugins.pagination.Page<>(1, 12), id, null).getRecords()).isEmpty();
    }
}
