package com.apex.motors.mapper;

import com.apex.motors.entity.Appointment;
import com.apex.motors.vo.AppointmentView;
import org.apache.ibatis.annotations.*;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;

public interface AppointmentMapper {
    @Select("""
        SELECT EXISTS(SELECT 1 FROM appointment
        WHERE user_id=#{userId} AND car_id=#{carId} AND appointment_time=#{appointmentTime}
          AND status IN ('PENDING_REVIEW','CONFIRMED'))
        """)
    boolean duplicate(Appointment appointment);

    @Insert("""
        INSERT INTO appointment(appointment_no, user_id, car_id, store_name, appointment_time,
                                contact_name, contact_phone, status)
        VALUES(#{appointmentNo}, #{userId}, #{carId}, #{storeName}, #{appointmentTime},
               #{contactName}, #{contactPhone}, 'PENDING_REVIEW')
        """)
    void insert(Appointment appointment);

    @Select("""
        SELECT a.appointment_no, COALESCE(c.name, '车型已移除'), a.store_name, a.appointment_time,
               a.contact_name, a.contact_phone, a.status, a.admin_remark, a.processed_at
        FROM appointment a LEFT JOIN car c ON c.id=a.car_id
        WHERE a.user_id=#{userId} ORDER BY a.created_at DESC, a.id DESC
        """)
    Page<AppointmentView> history(Page<AppointmentView> page, long userId);

    @Select("SELECT status FROM appointment WHERE user_id=#{userId} AND appointment_no=#{number}")
    String status(@Param("userId") long userId, @Param("number") String number);

    @Update("""
        UPDATE appointment SET status='CANCELLED'
        WHERE user_id=#{userId} AND appointment_no=#{number} AND status='PENDING_REVIEW'
        """)
    int cancel(@Param("userId") long userId, @Param("number") String number);
}
