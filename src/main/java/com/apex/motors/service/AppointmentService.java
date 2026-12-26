package com.apex.motors.service;

import com.apex.motors.dto.AppointmentForm;
import com.apex.motors.entity.Appointment;
import com.apex.motors.entity.Car;
import com.apex.motors.mapper.*;
import com.apex.motors.vo.*;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import java.time.*;
import java.time.format.DateTimeParseException;
import java.time.temporal.ChronoUnit;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import java.util.List;
import java.util.UUID;
import static org.springframework.http.HttpStatus.*;

@Service
public class AppointmentService {
    private final AppointmentMapper appointments;
    private final UserMapper users;
    private final CarMapper cars;
    private final CarService catalog;
    private final Clock clock;

    @org.springframework.beans.factory.annotation.Autowired
    public AppointmentService(AppointmentMapper appointments, UserMapper users, CarMapper cars, CarService catalog) {
        this(appointments, users, cars, catalog, Clock.system(ZoneId.of("Asia/Shanghai")));
    }

    AppointmentService(AppointmentMapper appointments, UserMapper users, CarMapper cars, CarService catalog, Clock clock) {
        this.appointments = appointments;
        this.users = users;
        this.cars = cars;
        this.catalog = catalog;
        this.clock = clock;
    }

    public LocalDateTime earliest() {
        return LocalDateTime.now(clock).truncatedTo(ChronoUnit.MINUTES).plusMinutes(1);
    }

    public List<CarMapper.DriveOption> driveOptions(Identity identity) {
        requireCustomer(identity);
        return cars.driveOptions();
    }

    public CarView vehicle(Identity identity, long carId) {
        requireCustomer(identity);
        return catalog.cards(List.of(visible(carId))).getFirst();
    }

    public Page<AppointmentView> history(int page, Identity identity) {
        requireCustomer(identity);
        if (page < 1) throw new IllegalArgumentException();
        return appointments.history(new Page<>(page, 12), identity.id());
    }

    @Transactional
    public void create(Identity identity, long carId, AppointmentForm form) {
        lockCustomer(identity);
        String name = required(form.contactName(), 50, "联系人");
        String phone = required(form.contactPhone(), 20, "联系电话");
        if (!phone.matches("[0-9+() -]+") || phone.replaceAll("[^0-9]", "").length() < 7) {
            throw new AppointmentException(BAD_REQUEST, "请输入有效联系电话，至少 7 位数字");
        }
        String store = required(form.storeName(), 100, "预约地点");
        LocalDateTime time;
        try {
            time = LocalDateTime.parse(required(form.appointmentTime(), 16, "预约时间"));
        } catch (DateTimeParseException ex) {
            throw new AppointmentException(BAD_REQUEST, "请输入有效预约时间");
        }
        visible(carId);
        if (time.isBefore(earliest()) || time.getYear() > 9999) {
            throw new AppointmentException(BAD_REQUEST, "请选择未来的预约时间");
        }
        var appointment = new Appointment("TD" + UUID.randomUUID().toString().replace("-", ""),
            identity.id(), carId, store, time, name, phone);
        if (appointments.duplicate(appointment)) {
            throw new AppointmentException(CONFLICT, "该车型在此时间已有预约，请更换时间");
        }
        appointments.insert(appointment);
    }

    @Transactional
    public void cancel(Identity identity, String number) {
        lockCustomer(identity);
        if (appointments.cancel(identity.id(), number) == 1) return;
        String status = appointments.status(identity.id(), number);
        if (status == null) throw new AppointmentException(NOT_FOUND, "预约记录不存在");
        throw new AppointmentException(CONFLICT, "仅待审核的预约可以取消");
    }

    private void requireCustomer(Identity identity) {
        if (!"CUSTOMER".equals(identity.role()) || !identity.equals(users.active(identity.id()))) {
            throw new AppointmentException(FORBIDDEN, "账号不可用");
        }
    }

    private void lockCustomer(Identity identity) {
        // 首次数据库读取就加锁，避免查重沿用等待锁之前的事务快照。
        if (!"CUSTOMER".equals(identity.role()) || !identity.equals(users.lockCustomer(identity.id()))) {
            throw new AppointmentException(FORBIDDEN, "账号不可用");
        }
    }

    private Car visible(long id) {
        if (id <= 0) throw new AppointmentException(BAD_REQUEST, "车型编号无效");
        var car = cars.visible(id);
        if (car == null) throw new AppointmentException(NOT_FOUND, "车型不存在或已下架");
        return car;
    }

    private String required(String field, int max, String label) {
        if (field == null || field.isBlank() || field.strip().length() > max) {
            throw new AppointmentException(BAD_REQUEST, label + "不能为空，最多 " + max + " 个字符");
        }
        return field.strip();
    }
}
