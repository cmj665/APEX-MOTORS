package com.apex.motors.controller;

import com.apex.motors.entity.User;
import com.apex.motors.mapper.*;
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
class AppointmentControllerTest {
    @Autowired MockMvc mvc;
    @Autowired UserMapper users;
    @Autowired AppointmentMapper appointments;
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

    private MockHttpServletRequestBuilder booking(MockHttpSession session, String time) {
        return write(session, "/test-drive").param("carId", "1").param("appointmentTime", time)
            .param("contactName", "张三").param("contactPhone", "13800000000").param("storeName", "上海展厅");
    }

    @Test
    void formAndPermissions() throws Exception {
        mvc.perform(get("/test-drive")).andExpect(redirectedUrl("/login?drive=true"));
        mvc.perform(get("/test-drive?carId=1")).andExpect(redirectedUrl("/login?carId=1&drive=true"));
        mvc.perform(get("/account/appointments")).andExpect(redirectedUrl("/login"));
        var admin = session("ADMIN");
        mvc.perform(booking(admin, "2035-01-01T10:30")).andExpect(status().isForbidden());
        var owner = session("CUSTOMER");
        mvc.perform(get("/test-drive").session(owner)).andExpect(view().name("drive-choice"))
            .andExpect(content().string(org.hamcrest.Matchers.containsString("SF90 Stradale")));
        mvc.perform(get("/test-drive?carId=1").session(owner)).andExpect(view().name("test-drive"))
            .andExpect(content().string(containsString("SF90 Stradale")));
        mvc.perform(get("/test-drive?carId=99999").session(owner)).andExpect(status().isNotFound());
        mvc.perform(post("/test-drive").session(owner)).andExpect(status().isForbidden());
        mvc.perform(booking(owner, "2020-01-01T10:30")).andExpect(status().isBadRequest())
            .andExpect(content().string(containsString("未来的预约时间")));
    }

    @Test
    void createListCancelAndIsolate() throws Exception {
        var owner = session("CUSTOMER");
        var other = session("CUSTOMER");
        long userId = ((Identity) owner.getAttribute("identity")).id();
        int stock = cars.visible(1).stock;
        String time = "2035-01-01T10:30";
        mvc.perform(booking(owner, time).param("userId", "0").param("status", "CONFIRMED"))
            .andExpect(redirectedUrl("/account/appointments"));
        mvc.perform(booking(owner, time)).andExpect(status().isConflict());
        var row = appointments.history(new com.baomidou.mybatisplus.extension.plugins.pagination.Page<>(1, 12), userId).getRecords().getFirst();
        assertThat(row.status()).isEqualTo("PENDING_REVIEW");
        String path = "/account/appointments/" + row.appointmentNo() + "/cancel";
        mvc.perform(get("/account/appointments").session(owner)).andExpect(content().string(containsString("取消预约")))
            .andExpect(content().string(containsString("2035-01-01 10:30")));
        mvc.perform(get("/account/appointments").session(other)).andExpect(content().string(not(containsString("张三"))));
        mvc.perform(write(other, path)).andExpect(status().isNotFound());
        mvc.perform(write(owner, path)).andExpect(redirectedUrl("/account/appointments"));
        mvc.perform(write(owner, path)).andExpect(status().isConflict());
        mvc.perform(get("/account/appointments").session(owner)).andExpect(content().string(containsString("已取消")))
            .andExpect(content().string(not(containsString("取消预约"))));
        mvc.perform(booking(owner, time)).andExpect(redirectedUrl("/account/appointments"));
        assertThat(appointments.history(new com.baomidou.mybatisplus.extension.plugins.pagination.Page<>(1, 12), userId).getRecords()).hasSize(2);
        assertThat(cars.visible(1).stock).isEqualTo(stock);
    }
}
