package com.apex.motors.mapper;

import com.apex.motors.dto.admin.AdminQuery;
import com.apex.motors.entity.User;
import com.apex.motors.mapper.admin.*;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.transaction.annotation.Transactional;
import java.util.UUID;
import static org.assertj.core.api.Assertions.*;

@SpringBootTest
@Transactional
class AdminMapperTest {
    @Autowired AdminCatalogMapper catalog;
    @Autowired AdminOperationsMapper operations;
    @Autowired UserMapper users;
    @Autowired JdbcTemplate db;

    @Test
    void catalogConstraintsAndMapping() {
        assertThatThrownBy(() -> db.update("UPDATE car SET stock=-1 WHERE id=1"))
            .isInstanceOf(org.springframework.dao.DataAccessException.class);
        assertThatThrownBy(() -> db.update("UPDATE car SET sku='APEX-001' WHERE id=2"))
            .isInstanceOf(org.springframework.dao.DuplicateKeyException.class);
        var car = catalog.lockCar(23);
        assertThat(car.acceleration0100).isEqualByComparingTo("2.8");
        assertThat(car.topSpeedKmh).isNull();
        assertThat(car.maxPowerKw).isEqualTo(566);
        assertThat(car.maxPowerPs).isNull();
    }

    @Test
    void paginationAndAssociations() {
        var query = new AdminQuery("SF90", "ON_SALE", 1L, null, 9L, null, null, null, null, 1, null);
        var result = catalog.vehicles(query.pagination("ON_SALE"), query, query.keyword());
        assertThat(result.getTotal()).isOne();
        assertThat(result.getRecords().getFirst().brand()).isEqualTo("法拉利");
        assertThat(catalog.brandUsage(1)).isEqualTo(4);
        assertThat(catalog.categoryUsage(9)).isPositive();
        assertThat(catalog.lockCategory(9).level).isEqualTo(2);
        var second = new AdminQuery("", "", null, null, null, null, null, null, null, 2, null);
        assertThat(catalog.vehicles(second.pagination(), second, second.keyword()).getRecords()).hasSize(10);
        assertThatThrownBy(() -> db.update("UPDATE car SET stock=-1 WHERE id=1"))
            .isInstanceOf(org.springframework.dao.DataAccessException.class);
    }

    @Test
    void usersAndAggregates() {
        var user = new User();
        user.username = UUID.randomUUID().toString();
        user.passwordHash = new org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder().encode("test-password");
        users.insert(user);
        assertThat(operations.changeUser(user.id, "ENABLED", "DISABLED")).isOne();
        assertThat(operations.user(user.id).status()).isEqualTo("DISABLED");
        assertThat(operations.counts().cars()).isEqualTo(24);
        assertThat(operations.counts().onSale()).isEqualTo(24);
        assertThat(operations.counts().users()).isPositive();
        assertThat(operations.counts().paid()).isNotNull();
    }
}
