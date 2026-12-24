package com.apex.motors.service.impl;

import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.stereotype.Service;
import java.util.Optional;

@Service
public class LoginService {
    private final JdbcTemplate jdbc;
    private final BCryptPasswordEncoder encoder = new BCryptPasswordEncoder();
    public LoginService(JdbcTemplate jdbc) { this.jdbc = jdbc; }
    public Optional<Long> authenticate(String username, String password) {
        if (username.isBlank() || username.length()>50 || password.isEmpty() || password.getBytes(java.nio.charset.StandardCharsets.UTF_8).length>72)
            return Optional.empty();
        return jdbc.query("select id,password_hash from `user` where username=? and status='ENABLED'",
            (rs,n) -> encoder.matches(password,rs.getString(2)) ? rs.getLong(1) : 0L, username)
            .stream().filter(id -> id>0).findFirst();
    }
}
