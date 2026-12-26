package com.apex.motors.controller;

import com.apex.motors.entity.User;
import com.apex.motors.entity.Car;
import com.apex.motors.mapper.CarMapper;
import com.baomidou.mybatisplus.core.conditions.update.UpdateWrapper;
import com.apex.motors.mapper.GarageItemMapper;
import com.apex.motors.mapper.UserMapper;
import com.apex.motors.vo.Identity;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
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
class ShoppingControllerTest {
    @Autowired MockMvc mvc;
    @Autowired UserMapper users;
    @Autowired GarageItemMapper items;
    @Autowired CarMapper cars;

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

    private MockHttpServletRequestBuilder write(MockHttpSession session, String path) {
        return post(path).session(session).param("csrf", (String) session.getAttribute("csrf"));
    }

    @Test
    void guardAndCompare() throws Exception {
        mvc.perform(get("/cart")).andExpect(redirectedUrl("/login"));
        mvc.perform(get("/compare")).andExpect(redirectedUrl("/login"));
        var manager = session("ADMIN");
        mvc.perform(get("/compare").session(manager)).andExpect(status().isForbidden());
        mvc.perform(write(manager, "/cart/add/1")).andExpect(status().isForbidden());
        var customer = session("CUSTOMER");
        mvc.perform(post("/compare/add/1").session(customer)).andExpect(status().isForbidden());
        mvc.perform(write(customer, "/compare/add/0")).andExpect(status().isBadRequest());
        mvc.perform(write(customer, "/compare/add/99999")).andExpect(status().isNotFound());
        for (int id : new int[]{1, 8, 2}) {
            mvc.perform(write(customer, "/compare/add/" + id)).andExpect(redirectedUrl("/compare"));
        }
        mvc.perform(write(customer, "/compare/add/4")).andExpect(redirectedUrl("/compare"))
            .andExpect(flash().attribute("compareNotice", containsString("最多对比 3 款")));
        mvc.perform(get("/compare").session(customer)).andExpect(content().string(containsString("1000 cv")))
            .andExpect(content().string(containsString("&lt;2.9 s")));
        cars.update(null, new UpdateWrapper<Car>().eq("id", 8).set("status", "OFF_SALE"));
        mvc.perform(get("/compare").session(customer)).andExpect(content().string(containsString("车型已下架")));
        mvc.perform(get("/compare").session(session("CUSTOMER"))).andExpect(content().string(containsString("还没有选择车型")));
        mvc.perform(write(customer, "/compare/1/remove")).andExpect(redirectedUrl("/compare"));
        mvc.perform(write(customer, "/compare/clear")).andExpect(redirectedUrl("/compare"));
    }

    @Test
    void comparisonSurvivesNewSessionAndCartUsesActualStock() throws Exception {
        var customer = session("CUSTOMER");
        mvc.perform(write(customer, "/compare/add/1")).andExpect(redirectedUrl("/compare"));
        var fresh = new MockHttpSession();
        fresh.setAttribute("identity", customer.getAttribute("identity"));
        mvc.perform(get("/compare").session(fresh)).andExpect(content().string(containsString("SF90 Stradale")));
        long user = ((Identity) customer.getAttribute("identity")).id();
        cars.update(null, new UpdateWrapper<Car>().eq("id", 1).set("stock", 7));
        for (int id = 1; id <= 6; id++) {
            mvc.perform(write(customer, "/cart/add/" + id)).andExpect(redirectedUrl("/cart"));
        }
        var first = items.items(user).getFirst();
        mvc.perform(write(customer, "/cart/" + first.id() + "/quantity")
            .param("version", "0").param("quantity", "6")).andExpect(redirectedUrl("/cart"));
        assertThat(items.items(user)).hasSize(6);
        assertThat(items.items(user).getFirst().quantity()).isEqualTo(6);
        mvc.perform(get("/checkout").session(customer)).andExpect(status().isOk());
    }

    @Test
    void cartOwnershipStockAndVersion() throws Exception {
        var owner = session("CUSTOMER");
        var other = session("CUSTOMER");
        long userId = ((Identity) owner.getAttribute("identity")).id();
        long otherId = ((Identity) other.getAttribute("identity")).id();
        cars.update(null, new UpdateWrapper<Car>().eq("id", 1).set("stock", 2).set("price", new java.math.BigDecimal("100.15")));
        for (int i = 0; i < 2; i++) {
            mvc.perform(write(owner, "/cart/add/1").param("userId", Long.toString(otherId)).param("price", "1"))
                .andExpect(redirectedUrl("/cart"));
        }
        mvc.perform(write(owner, "/cart/add/1")).andExpect(status().isConflict());
        var item = items.items(userId).getFirst();
        assertThat(item.quantity()).isEqualTo(2);
        assertThat(items.items(otherId)).isEmpty();
        String path = "/cart/" + item.id();
        mvc.perform(write(other, path + "/remove").param("version", "1")).andExpect(status().isNotFound());
        mvc.perform(write(owner, path + "/quantity").param("quantity", "4").param("version", "1"))
            .andExpect(status().isConflict());
        mvc.perform(write(owner, path + "/quantity").param("quantity", "1").param("version", "0"))
            .andExpect(status().isConflict());
        mvc.perform(get("/cart").session(owner)).andExpect(content().string(containsString("200.30")));
        cars.update(null, new UpdateWrapper<Car>().eq("id", 1).set("stock", 0));
        mvc.perform(get("/cart").session(owner)).andExpect(content().string(containsString("售罄")));
        mvc.perform(write(owner, path + "/remove").param("version", "1")).andExpect(redirectedUrl("/cart"));
        assertThat(items.items(userId)).isEmpty();
    }
}
