package com.apex.motors.controller;

import com.apex.motors.entity.User;
import com.apex.motors.mapper.*;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.mock.web.MockHttpSession;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.transaction.annotation.Transactional;
import java.util.UUID;
import static org.assertj.core.api.Assertions.assertThat;
import static org.hamcrest.Matchers.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@SpringBootTest
@AutoConfigureMockMvc
@Transactional
class AccountControllerTest {
    @Autowired MockMvc mvc;
    @Autowired UserMapper users;
    @Autowired FavoriteMapper favorites;

    @Test
    void loginShowsChironExteriorAndBrandFooter() throws Exception {
        mvc.perform(get("/login")).andExpect(status().isOk())
            .andExpect(content().string(containsString("cars/bugatti/chiron-super-sport/detail-1.jpg")))
            .andExpect(content().string(containsString("APEX MOTORS")))
            .andExpect(content().string(not(containsString("课程演示"))));
    }

    @Test
    void registerCustomerAndLogin() throws Exception {
        var session = new MockHttpSession();
        mvc.perform(get("/register").session(session)).andExpect(content().string(containsString("确认密码")));
        mvc.perform(post("/register").session(session)).andExpect(status().isForbidden());
        String name = UUID.randomUUID().toString();
        var request = post("/register").session(session).param("csrf", token(session))
            .param("username", name).param("password", "test-password").param("confirmation", "test-password")
            .param("role", "ADMIN").param("status", "DISABLED");
        mvc.perform(request).andExpect(redirectedUrl("/login"));
        var user = users.credentials(name);
        assertThat(user.role).isEqualTo("CUSTOMER");
        assertThat(new BCryptPasswordEncoder().matches("test-password", user.passwordHash)).isTrue();
        mvc.perform(request).andExpect(content().string(containsString("用户名已被使用")))
            .andExpect(content().string(not(containsString("test-password"))));
        user.username = name;
        login(user, "/login", true);
    }

    private User account(String role, String status) {
        var user = new User();
        user.username = UUID.randomUUID().toString();
        user.passwordHash = new BCryptPasswordEncoder().encode("test-password");
        user.status = status;
        user.role = role;
        users.insert(user);
        return user;
    }

    private MockHttpSession login(User user, String path, boolean success) throws Exception {
        var session = new MockHttpSession();
        mvc.perform(get(path).session(session)).andExpect(content().string(containsString("name=\"csrf\"")));
        var oldId = session.getId();
        var result = mvc.perform(post(path).session(session).param("csrf", token(session))
            .param("username", user.username).param("password", "test-password"));
        if (success) {
            result.andExpect(redirectedUrl(path.equals("/login") ? "/garage" : "/admin"));
            assertThat(session.getId()).isNotEqualTo(oldId);
        } else {
            result.andExpect(status().isOk()).andExpect(content().string(containsString("用户名或密码无效")))
                .andExpect(content().string(not(containsString("test-password"))));
            assertThat(session.getAttribute("identity")).isNull();
        }
        return session;
    }

    private String token(MockHttpSession session) {
        return (String) session.getAttribute("csrf");
    }

    @Test
    void rolesAndStatus() throws Exception {
        mvc.perform(get("/garage")).andExpect(redirectedUrl("/login"));
        mvc.perform(post("/login")).andExpect(status().isForbidden());
        login(account("CUSTOMER", "DISABLED"), "/login", false);
        var admin = account("ADMIN", "ENABLED");
        login(admin, "/login", false);
        var manager = login(admin, "/admin/login", true);
        mvc.perform(get("/admin").session(manager)).andExpect(status().isOk());
        mvc.perform(post("/garage/favorites/1").session(manager).param("csrf", token(manager)))
            .andExpect(status().isForbidden());
        var customer = account("CUSTOMER", "ENABLED");
        login(customer, "/admin/login", false);
        var session = login(customer, "/login", true);
        mvc.perform(get("/admin").session(session)).andExpect(status().isForbidden());
        customer.status = "DISABLED";
        users.updateById(customer);
        mvc.perform(get("/garage").session(session)).andExpect(redirectedUrl("/login"));
        assertThat(session.isInvalid()).isTrue();
    }

    @Test
    void favoritesIgnoreForgedOwnerAndSurviveLogout() throws Exception {
        var owner = account("CUSTOMER", "ENABLED");
        var other = account("CUSTOMER", "ENABLED");
        var session = login(owner, "/login", true);
        mvc.perform(post("/garage/favorites/1").session(session)).andExpect(status().isForbidden());
        mvc.perform(post("/garage/favorites/99999").session(session).param("csrf", token(session)))
            .andExpect(status().isNotFound());
        for (int i = 0; i < 2; i++) {
            mvc.perform(post("/garage/favorites/1").session(session).param("csrf", token(session))
                .param("userId", other.id.toString()).param("role", "ADMIN")).andExpect(redirectedUrl("/cars/1"));
        }
        mvc.perform(post("/logout").session(session).param("csrf", token(session))).andExpect(redirectedUrl("/"));
        assertThat(session.isInvalid()).isTrue();
        var stranger = login(other, "/login", true);
        mvc.perform(get("/garage").session(stranger)).andExpect(content().string(containsString("尚未收藏")));
        mvc.perform(post("/garage/favorites/1/remove").session(stranger).param("csrf", token(stranger))
            .param("userId", owner.id.toString())).andExpect(redirectedUrl("/garage"));
        var restored = login(owner, "/login", true);
        mvc.perform(get("/garage").session(restored)).andExpect(content().string(containsString("收藏 · 1")));
        assertThat(favorites.contains(owner.id, 1)).isTrue();
    }
}
