package com.apex.motors.controller;

import com.apex.motors.entity.User;
import com.apex.motors.mapper.*;
import com.apex.motors.vo.*;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.mock.web.MockHttpSession;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.request.MockHttpServletRequestBuilder;
import org.springframework.transaction.annotation.Transactional;
import java.util.UUID;
import static org.assertj.core.api.Assertions.assertThat;
import static org.hamcrest.Matchers.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@SpringBootTest
@AutoConfigureMockMvc
@Transactional
class OrderControllerTest {
    @Autowired MockMvc mvc;
    @Autowired UserMapper users;
    @Autowired GarageItemMapper garage;
    @Autowired OrderMapper orders;
    @Autowired JdbcTemplate db;

    private MockHttpSession session(String role) throws Exception {
        var user = new User();
        user.username = UUID.randomUUID().toString();
        user.passwordHash = new org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder().encode("test-password");
        user.role = role;
        users.insert(user);
        var session = new MockHttpSession();
        session.setAttribute("identity", new Identity(user.id, role));
        mvc.perform(get("/cars/1").session(session)).andExpect(status().isOk());
        return session;
    }

    @Test
    void accountListsPaginateAndRetainOrderFilter() throws Exception {
        var customer = session("CUSTOMER");
        long id = owner(customer);
        db.update("INSERT INTO favorite(user_id,car_id) SELECT ?,id FROM car WHERE id<=13", id);
        for (int i = 0; i < 13; i++) {
            db.update("""
                INSERT INTO sales_order(order_no,user_id,status,total_amount,contact_name,contact_phone)
                VALUES (?,?,'PENDING_PAYMENT',100,'测试','13800000000')
                """, UUID.randomUUID().toString(), id);
        }
        mvc.perform(get("/garage").session(customer)).andExpect(status().isOk())
            .andExpect(content().string(containsString("收藏 · 13")))
            .andExpect(content().string(containsString("page=2")));
        mvc.perform(get("/account/orders?status=PENDING_PAYMENT").session(customer))
            .andExpect(status().isOk()).andExpect(content().string(containsString("page=2&amp;status=PENDING_PAYMENT")));
        mvc.perform(get("/account/orders?page=2&status=PENDING_PAYMENT").session(customer))
            .andExpect(model().attribute("orders", hasSize(1)));
        mvc.perform(get("/account/appointments?page=0").session(customer)).andExpect(status().isBadRequest());
    }

    private long owner(MockHttpSession session) {
        return ((Identity) session.getAttribute("identity")).id();
    }

    private MockHttpServletRequestBuilder write(MockHttpSession session, String path) {
        return post(path).session(session).param("csrf", (String) session.getAttribute("csrf"));
    }

    @Test
    void checkoutOnlySelectedItemsAndRejectForeignIds() throws Exception {
        var customer = session("CUSTOMER");
        var other = session("CUSTOMER");
        long userId = owner(customer);
        garage.insert(userId, 1);
        garage.insert(userId, 2);
        garage.insert(owner(other), 3);
        var items = garage.items(userId);
        String selected = String.valueOf(items.getFirst().id());
        String foreign = String.valueOf(garage.items(owner(other)).getFirst().id());
        mvc.perform(get("/checkout?selection=true").session(customer)).andExpect(status().isBadRequest());
        mvc.perform(get("/checkout").session(customer).param("itemIds", selected, foreign))
            .andExpect(status().isNotFound());
        mvc.perform(get("/checkout").session(customer).param("itemIds", selected, selected))
            .andExpect(status().isBadRequest());
        mvc.perform(get("/checkout").session(customer).param("itemIds", selected))
            .andExpect(status().isOk()).andExpect(content().string(containsString("4,988,000.00")))
            .andExpect(content().string(not(containsString("296 GTB"))));
        var quote = (Checkout) customer.getAttribute("confirmation");
        db.update("UPDATE car SET status='OFF_SALE' WHERE id=2");
        mvc.perform(write(customer, "/checkout").param("token", quote.token())
            .param("contactName", "张三").param("contactPhone", "13800000000")
            .param("itemIds", foreign)).andExpect(redirectedUrl("/account/orders/" + quote.token()));
        assertThat(garage.items(userId)).containsExactly(items.getLast());
        assertThat(orders.items(orders.find(userId, quote.token()).id())).hasSize(1);
        assertThat(garage.items(owner(other))).hasSize(1);
    }

    private String place(MockHttpSession session) throws Exception {
        garage.insert(owner(session), 1);
        garage.insert(owner(session), 2);
        mvc.perform(get("/checkout").session(session)).andExpect(view().name("checkout"))
            .andExpect(content().string(containsString("7,976,000.00")));
        String token = ((Checkout) session.getAttribute("confirmation")).token();
        var submit = write(session, "/checkout").param("token", token).param("contactName", "张三")
            .param("contactPhone", "13800000000").param("purchaseNote", "试车").param("totalAmount", "1")
            .param("userId", "0");
        mvc.perform(submit).andExpect(redirectedUrl("/account/orders/" + token));
        mvc.perform(submit).andExpect(status().isConflict());
        assertThat(garage.items(owner(session))).isEmpty();
        assertThat(orders.history(new com.baomidou.mybatisplus.extension.plugins.pagination.Page<>(1, 12), owner(session), null).getRecords()).hasSize(1);
        return token;
    }

    @Test
    void checkoutPayAndSnapshot() throws Exception {
        var customer = session("CUSTOMER");
        var other = session("CUSTOMER");
        String number = place(customer);
        String path = "/account/orders/" + number;
        String payment = "/payment/" + number;
        mvc.perform(get(path).session(other)).andExpect(status().isNotFound());
        mvc.perform(write(other, path + "/cancel")).andExpect(status().isNotFound());
        mvc.perform(write(other, payment + "/success")).andExpect(status().isNotFound());
        mvc.perform(get(payment).session(customer)).andExpect(content().string(containsString("模拟支付")))
            .andExpect(content().string(not(containsString("教学模拟"))));
        mvc.perform(write(customer, payment + "/failure")).andExpect(redirectedUrl(path));
        var order = orders.find(owner(customer), number);
        assertThat(order.pending()).isTrue();
        assertThat(orders.payment(order.id())).isNull();
        mvc.perform(write(customer, payment + "/success").param("amount", "1")).andExpect(redirectedUrl(path));
        var receipt = orders.payment(order.id());
        assertThat(receipt.amount()).isEqualByComparingTo("7976000.00");
        mvc.perform(write(customer, payment + "/success")).andExpect(status().isConflict());
        mvc.perform(write(customer, path + "/cancel")).andExpect(status().isConflict());
        assertThat(orders.payment(order.id())).isEqualTo(receipt);
        assertThat(orders.find(owner(customer), number).paidAt()).isEqualTo(receipt.paidAt());
        db.update("UPDATE car SET name='改名',price=1,cover_image='changed.jpg',status='OFF_SALE' WHERE id=1");
        mvc.perform(get(path).session(customer)).andExpect(content().string(containsString("SF90 Stradale")))
            .andExpect(content().string(containsString("7,976,000.00")))
            .andExpect(content().string(containsString(receipt.paymentNo())))
            .andExpect(content().string(not(containsString("changed.jpg"))));
        mvc.perform(get("/account/orders?status=PAID").session(customer)).andExpect(content().string(containsString(number)));
        mvc.perform(get("/account/orders?status=CANCELLED").session(customer)).andExpect(content().string(not(containsString(number))));
    }

    @Test
    void cancelRestoresOnceEvenAfterDelisting() throws Exception {
        var customer = session("CUSTOMER");
        String number = place(customer);
        String path = "/account/orders/" + number + "/cancel";
        mvc.perform(get(path).session(customer)).andExpect(view().name("cancel-order"));
        db.update("UPDATE car SET status='OFF_SALE',stock=stock+2 WHERE id=1");
        mvc.perform(write(customer, path)).andExpect(redirectedUrl("/account/orders/" + number));
        mvc.perform(write(customer, path)).andExpect(status().isConflict());
        mvc.perform(write(customer, "/payment/" + number + "/success")).andExpect(status().isConflict());
        assertThat(db.queryForObject("SELECT stock FROM car WHERE id=1", Integer.class)).isEqualTo(5);
        assertThat(db.queryForList("SELECT change_qty FROM stock_log WHERE ref_order_no=? ORDER BY id",
            Integer.class, number)).containsExactly(-1, -1, 1, 1);
        assertThat(garage.items(owner(customer))).isEmpty();
    }

    @Test
    void accessAndInvalidRequests() throws Exception {
        mvc.perform(get("/checkout")).andExpect(redirectedUrl("/login"));
        mvc.perform(get("/account/orders").session(session("ADMIN"))).andExpect(status().isForbidden());
        var customer = session("CUSTOMER");
        mvc.perform(post("/checkout").session(customer)).andExpect(status().isForbidden());
        mvc.perform(get("/checkout").session(customer)).andExpect(status().isConflict());
        mvc.perform(get("/account/orders?status=INVALID").session(customer)).andExpect(status().isBadRequest());
    }
}
