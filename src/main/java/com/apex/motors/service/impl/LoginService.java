package com.apex.motors.service.impl;

import com.apex.motors.dto.LoginForm;
import com.apex.motors.entity.User;
import org.springframework.dao.DuplicateKeyException;
import com.apex.motors.mapper.UserMapper;
import com.apex.motors.vo.Identity;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.stereotype.Service;
import java.util.Optional;

@Service
public class LoginService {
    private final UserMapper users;
    private final BCryptPasswordEncoder encoder = new BCryptPasswordEncoder();
    private final String dummyHash = encoder.encode("unused");

    public LoginService(UserMapper users) {
        this.users = users;
    }

    public String register(LoginForm form, String confirmation) {
        if (form.username().isBlank() || form.username().length() > 50) {
            return "请输入 1 至 50 个字符的用户名";
        }
        if (!form.valid() || form.password().isBlank() || form.password().length() < 8) {
            return "密码至少 8 个字符，最多 72 个 UTF-8 字节，不能全为空白";
        }
        if (!form.password().equals(confirmation)) return "两次输入的密码不一致";

        var user = new User();
        user.username = form.username();
        user.passwordHash = encoder.encode(form.password());
        user.role = "CUSTOMER";
        user.status = "ENABLED";
        try {
            users.insert(user);
        } catch (DuplicateKeyException duplicate) {
            return "用户名已被使用，请换一个";
        }
        return null;
    }

    public Optional<Identity> authenticate(LoginForm form, boolean admin) {
        if (!form.valid()) return Optional.empty();
        var user = users.credentials(form.username());
        // 未找到账号时也执行 BCrypt，减少按响应时间枚举账号的风险。
        boolean matches = encoder.matches(form.password(), user == null ? dummyHash : user.passwordHash);
        if (!matches || user == null || admin != "ADMIN".equals(user.role)) return Optional.empty();
        return Optional.of(new Identity(user.id, user.role));
    }

    public boolean active(Identity identity) {
        return identity.equals(users.active(identity.id()));
    }
}
