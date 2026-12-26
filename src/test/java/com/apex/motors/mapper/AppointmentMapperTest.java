package com.apex.motors.mapper;

import com.apex.motors.entity.Appointment;
import com.apex.motors.entity.User;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.transaction.annotation.Transactional;
import java.time.LocalDateTime;
import java.util.UUID;
import static org.assertj.core.api.Assertions.assertThat;

@SpringBootTest
@Transactional
class AppointmentMapperTest {
    @Autowired AppointmentMapper appointments;
    @Autowired UserMapper users;
    @Autowired JdbcTemplate db;

    @Test
    void mysqlRoundTripAndConditionalCancel() {
        var user = new User();
        user.username = UUID.randomUUID().toString();
        user.passwordHash = new org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder().encode("test-password");
        users.insert(user);
        var number = UUID.randomUUID().toString();
        var time = LocalDateTime.of(2035, 5, 1, 10, 30);
        var booking = new Appointment(number, user.id, 1, "上海展厅", time, "张三", "13800000000");
        assertThat(users.lockCustomer(user.id)).isEqualTo(users.active(user.id));
        assertThat(appointments.duplicate(booking)).isFalse();
        appointments.insert(booking);
        assertThat(appointments.duplicate(booking)).isTrue();
        var row = appointments.history(new com.baomidou.mybatisplus.extension.plugins.pagination.Page<>(1, 12), user.id).getRecords().getFirst();
        assertThat(row.carName()).isEqualTo("SF90 Stradale");
        assertThat(row.appointmentTime()).isEqualTo(time);
        assertThat(row.contactName()).isEqualTo("张三");
        assertThat(row.contactPhone()).isEqualTo("13800000000");
        assertThat(row.storeName()).isEqualTo("上海展厅");
        assertThat(appointments.history(new com.baomidou.mybatisplus.extension.plugins.pagination.Page<>(1, 12), 0).getRecords()).isEmpty();
        assertThat(appointments.cancel(0, number)).isZero();
        assertThat(appointments.cancel(user.id, number)).isOne();
        assertThat(appointments.cancel(user.id, number)).isZero();
        assertThat(appointments.status(user.id, number)).isEqualTo("CANCELLED");
        assertThat(appointments.duplicate(booking)).isFalse();

        for (String status : new String[]{"CONFIRMED", "REJECTED"}) {
            db.update("UPDATE appointment SET status=? WHERE appointment_no=?", status, number);
            assertThat(appointments.cancel(user.id, number)).isZero();
            assertThat(appointments.status(user.id, number)).isEqualTo(status);
            assertThat(appointments.duplicate(booking)).isEqualTo(status.equals("CONFIRMED"));
        }
    }
}
