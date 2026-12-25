package com.apex.motors.service;

import com.apex.motors.dto.LoginForm;
import com.apex.motors.entity.User;
import com.apex.motors.mapper.*;
import com.apex.motors.service.impl.LoginService;
import com.apex.motors.vo.Identity;
import org.junit.jupiter.api.Test;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.*;

class AccountServiceTest {
    @Test
    void registrationRejectsInvalidInputBeforeInsert() {
        var users = mock(UserMapper.class);
        var service = new LoginService(users);
        assertThat(service.register(new LoginForm(" ", "password"), "password")).isNotNull();
        assertThat(service.register(new LoginForm("driver", "short"), "short")).isNotNull();
        assertThat(service.register(new LoginForm("driver", "密".repeat(25)), "密".repeat(25))).isNotNull();
        assertThat(service.register(new LoginForm("driver", "password"), "different")).isNotNull();
        verifyNoInteractions(users);
    }

    @Test
    void loginRequiresCorrectPasswordAndRole() {
        var users = mock(UserMapper.class);
        var service = new LoginService(users);
        var user = new User();
        user.id = 4L;
        user.role = "ADMIN";
        user.passwordHash = new BCryptPasswordEncoder().encode("correct");
        when(users.credentials("admin")).thenReturn(user);
        var form = new LoginForm("admin", "correct");
        assertThat(service.authenticate(form, true)).contains(new Identity(4, "ADMIN"));
        assertThat(service.authenticate(form, false)).isEmpty();
        assertThat(service.authenticate(new LoginForm("admin", "wrong"), true)).isEmpty();
        assertThat(service.authenticate(new LoginForm("admin", "密".repeat(25)), true)).isEmpty();
        assertThat(service.active(new Identity(4, "ADMIN"))).isFalse();
    }

    @Test
    void unavailableCarIsNeverAdded() {
        var favorites = mock(FavoriteMapper.class);
        var service = new GarageService(favorites, mock(UserMapper.class), mock(CarMapper.class), mock(CarService.class));
        assertThat(service.add(3, 7)).isFalse();
        verifyNoInteractions(favorites);
        service.remove(3, 7);
        verify(favorites).remove(3, 7);
    }
}
