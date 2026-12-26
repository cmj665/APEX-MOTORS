package com.apex.motors.controller;

import com.apex.motors.entity.User;
import com.apex.motors.mapper.UserMapper;
import com.apex.motors.vo.Identity;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.mock.web.MockHttpSession;
import org.springframework.mock.web.MockMultipartFile;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.transaction.annotation.Transactional;
import java.util.UUID;
import static org.hamcrest.Matchers.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@SpringBootTest
@AutoConfigureMockMvc
@Transactional
class AdminControllerTest {
    @Autowired MockMvc mvc;
    @Autowired UserMapper users;
    @Autowired com.apex.motors.mapper.CarMapper cars;

    private MockHttpSession session(String role) throws Exception {
        var user = new User();
        user.username = UUID.randomUUID().toString();
        user.passwordHash = new org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder().encode("test-password");
        user.role = role;
        users.insert(user);
        var session = new MockHttpSession();
        session.setAttribute("identity", new Identity(user.id, role));
        mvc.perform(get("/cars").session(session)).andExpect(status().isOk());
        return session;
    }

    @Test
    void routesAndPermissions() throws Exception {
        var admin = session("ADMIN");
        var customer = session("CUSTOMER");
        for (String path : new String[]{"/admin","/admin/brands","/admin/brands/1","/admin/brands/new",
                "/admin/categories","/admin/cars","/admin/cars/new","/admin/cars/1","/admin/inventory",
                "/admin/inventory/logs","/admin/orders","/admin/appointments","/admin/users"}) {
            mvc.perform(get(path)).andExpect(redirectedUrl("/admin/login"));
            mvc.perform(get(path).session(customer)).andExpect(status().isForbidden());
            mvc.perform(get(path).session(admin)).andExpect(status().isOk())
                .andExpect(content().string(containsString("管理后台")));
        }
        mvc.perform(post("/admin/cars/1/sale").session(customer).param("role","ADMIN")).andExpect(status().isForbidden());
        mvc.perform(post("/admin/brands/1/delete").session(admin)).andExpect(status().isForbidden());
        mvc.perform(get("/admin/cars?page=-1").session(admin)).andExpect(status().isBadRequest());
        mvc.perform(get("/admin/users").session(admin)).andExpect(content().string(not(containsString("$2a$"))));
    }

    @Test
    void invalidUploadAndIllegalTransitions() throws Exception {
        var admin = session("ADMIN");
        var token = (String) admin.getAttribute("csrf");
        for (String name : new String[]{"../escape.jpg", "fake.jpg", "fake.svg"}) {
            var file = new MockMultipartFile("file", name, "image/jpeg", "not an image".getBytes());
            mvc.perform(multipart("/admin/cars/1/images").file(file).session(admin)
                .param("csrf", token).param("version", cars.selectById(1L).version.toString()).param("sortOrder","1")
                .param("viewType","DETAIL").param("sourceType","SELF_CREATED").param("license","自制"))
                .andExpect(status().isBadRequest());
        }
        mvc.perform(post("/admin/orders/unknown/deliver").session(admin).param("csrf",token)
            .param("target","PAID")).andExpect(status().isBadRequest());
        mvc.perform(post("/admin/appointments/unknown/review").session(admin).param("csrf",token)
            .param("target","CANCELLED").param("remark","非法状态")).andExpect(status().isBadRequest());
        mvc.perform(post("/admin/inventory/1").session(admin).param("csrf",token)
            .param("change","-100").param("reason","减少库存")).andExpect(status().isConflict());
    }

    @Test
    void disableInvalidatesSessionAndRejectsAdminChanges() throws Exception {
        var admin = session("ADMIN");
        var customer = session("CUSTOMER");
        long id = ((Identity) customer.getAttribute("identity")).id();
        long adminId = ((Identity) admin.getAttribute("identity")).id();
        String csrf = (String) admin.getAttribute("csrf");
        mvc.perform(post("/admin/users/" + adminId + "/status").session(admin).param("csrf", csrf)
            .param("status", "DISABLED")).andExpect(status().isForbidden());
        mvc.perform(post("/admin/users/" + id + "/status").session(admin).param("csrf", csrf)
            .param("status","DISABLED").param("role","ADMIN")).andExpect(redirectedUrl("/admin/users/" + id));
        mvc.perform(get("/cart").session(customer)).andExpect(redirectedUrl("/login"));
        mvc.perform(post("/admin/brands/1/delete").session(admin).param("csrf",csrf))
            .andExpect(status().isConflict()).andExpect(content().string(containsString("已有车型")));
    }
}
