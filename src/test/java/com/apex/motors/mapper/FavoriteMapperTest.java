package com.apex.motors.mapper;

import com.apex.motors.entity.User;
import com.apex.motors.vo.Identity;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.transaction.annotation.Transactional;
import java.util.UUID;
import static org.assertj.core.api.Assertions.assertThat;

@SpringBootTest
@Transactional
class FavoriteMapperTest {
    @Autowired UserMapper users;
    @Autowired FavoriteMapper favorites;

    @Test
    void usernameIsUniqueInMysql() {
        var user = new User();
        user.username = UUID.randomUUID().toString();
        user.passwordHash = new BCryptPasswordEncoder().encode("test-password");
        users.insert(user);
        user.id = null;
        org.assertj.core.api.Assertions.assertThatThrownBy(() -> users.insert(user))
            .isInstanceOf(org.springframework.dao.DuplicateKeyException.class);
    }

    @Test
    void mysqlRoundTripAndOwnership() {
        var user = new User();
        user.username = UUID.randomUUID().toString();
        user.passwordHash = new BCryptPasswordEncoder().encode("test-password");
        users.insert(user);
        assertThat(users.credentials(user.username).passwordHash).isEqualTo(user.passwordHash);
        assertThat(users.active(user.id)).isEqualTo(new Identity(user.id, "CUSTOMER"));
        favorites.add(user.id, 1);
        favorites.add(user.id, 1);
        assertThat(favorites.visibleCars(new com.baomidou.mybatisplus.extension.plugins.pagination.Page<>(1, 12), user.id).getRecords()).extracting(car -> car.id).containsExactly(1L);
        assertThat(favorites.remove(0, 1)).isZero();
        assertThat(favorites.contains(user.id, 1)).isTrue();
        assertThat(favorites.remove(user.id, 1)).isOne();
        assertThat(favorites.visibleCars(new com.baomidou.mybatisplus.extension.plugins.pagination.Page<>(1, 12), user.id).getRecords()).isEmpty();
    }
}
