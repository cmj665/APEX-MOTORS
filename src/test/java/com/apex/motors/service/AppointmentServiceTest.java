package com.apex.motors.service;

import com.apex.motors.dto.AppointmentForm;
import com.apex.motors.entity.Car;
import com.apex.motors.mapper.*;
import com.apex.motors.vo.Identity;
import org.junit.jupiter.api.Test;
import java.time.*;
import static org.assertj.core.api.Assertions.*;
import static org.mockito.Mockito.*;

class AppointmentServiceTest {
    private final AppointmentMapper appointments = mock(AppointmentMapper.class);
    private final UserMapper users = mock(UserMapper.class);
    private final CarMapper cars = mock(CarMapper.class);
    private final Identity customer = new Identity(1, "CUSTOMER");
    private final Clock clock = Clock.fixed(Instant.parse("2026-01-01T02:00:30Z"), ZoneId.of("Asia/Shanghai"));
    private final AppointmentService service = new AppointmentService(appointments, users, cars, mock(CarService.class), clock);

    AppointmentServiceTest() {
        when(users.active(1)).thenReturn(customer);
        when(users.lockCustomer(1)).thenReturn(customer);
        when(cars.visible(1)).thenReturn(new Car());
    }

    private AppointmentForm form(String time) {
        return new AppointmentForm("李明", "13800000000", time, "上海展厅");
    }

    @Test
    void timeBoundaryAndInputValidation() {
        for (String time : new String[]{"2026-01-01T10:00", "2025-12-31T23:59", "2026-02-30T11:00", ""}) {
            assertThatThrownBy(() -> service.create(customer, 1, form(time))).isInstanceOf(AppointmentException.class);
        }
        var invalid = new AppointmentForm("李明", "abc", "2026-01-01T10:01", "上海展厅");
        assertThatThrownBy(() -> service.create(customer, 1, invalid)).hasMessageContaining("联系电话");
        verifyNoInteractions(appointments);
        service.create(customer, 1, form("2026-01-01T10:01"));
        verify(appointments).insert(argThat(a -> a.userId() == 1 && a.carId() == 1 && a.appointmentNo().length() == 34));
    }

    @Test
    void duplicateAndUnavailableVehicle() {
        when(appointments.duplicate(any())).thenReturn(true);
        var form = form("2026-01-01T10:01");
        assertThatThrownBy(() -> service.create(customer, 1, form)).hasMessageContaining("已有预约");
        assertThatThrownBy(() -> service.create(customer, 2, form)).hasMessageContaining("已下架");
        verify(appointments, never()).insert(any());
    }

    @Test
    void permissionsAndTerminalStates() {
        assertThatThrownBy(() -> service.history(1, new Identity(2, "ADMIN"))).hasMessageContaining("账号不可用");
        assertThatThrownBy(() -> service.cancel(new Identity(2, "CUSTOMER"), "TD1")).hasMessageContaining("账号不可用");
        verifyNoInteractions(appointments);
        for (String status : new String[]{"CONFIRMED", "CANCELLED", "REJECTED"}) {
            when(appointments.status(1, "TD1")).thenReturn(status);
            assertThatThrownBy(() -> service.cancel(customer, "TD1")).hasMessageContaining("仅待审核");
        }
        assertThatThrownBy(() -> service.cancel(customer, "TD2")).hasMessageContaining("不存在");
    }
}
