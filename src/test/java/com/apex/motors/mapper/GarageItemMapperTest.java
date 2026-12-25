package com.apex.motors.mapper;

import com.apex.motors.entity.GarageItem;
import com.apex.motors.entity.User;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.transaction.annotation.Transactional;
import java.util.UUID;
import static org.assertj.core.api.Assertions.assertThat;

@SpringBootTest
@Transactional
class GarageItemMapperTest {
    @Autowired UserMapper users;
    @Autowired GarageItemMapper items;
    @Autowired JdbcTemplate db;

    @Test
    void ownerVersionAndCurrentCarData() {
        var user = new User();
        user.username = UUID.randomUUID().toString();
        user.passwordHash = new org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder().encode("test-password");
        users.insert(user);
        assertThat(items.lockOwner(user.id)).isEqualTo(user.id);
        items.insert(user.id, 1);
        var first = items.items(user.id).getFirst();
        assertThat(first.quantity()).isOne();
        assertThat(first.version()).isZero();
        var changed = new GarageItem(first.id(), user.id, 1, 2, 0);
        assertThat(items.update(changed)).isOne();
        assertThat(items.update(changed)).isZero();
        assertThat(items.remove(first)).isZero();
        var other = new GarageItem(first.id(), 0, 1, 1, 1);
        assertThat(items.remove(other)).isZero();
        assertThat(items.update(other)).isZero();
        assertThat(items.rows(0)).isEmpty();

        db.update("UPDATE car SET price=123.45, stock=0, status='OFF_SALE' WHERE id=1");
        var row = items.rows(user.id).getFirst();
        assertThat(row.price()).isEqualByComparingTo("123.45");
        assertThat(row.cover()).isNotBlank();
        assertThat(row.quantity()).isEqualTo(2);
        assertThat(row.stock()).isZero();
        assertThat(row.available()).isFalse();
        assertThat(items.remove(items.items(user.id).getFirst())).isOne();
        assertThat(items.rows(user.id)).isEmpty();
    }
}
