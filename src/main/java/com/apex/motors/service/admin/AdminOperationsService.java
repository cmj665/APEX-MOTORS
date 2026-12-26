package com.apex.motors.service.admin;

import com.apex.motors.dto.admin.AdminQuery;
import com.apex.motors.dto.admin.CatalogForms.Adjustment;
import com.apex.motors.vo.admin.AdminView.*;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;

public interface AdminOperationsService {
    Dashboard dashboard();
    Page<UserRow> users(AdminQuery query);
    UserRow user(long id);
    void changeUser(long id, String status);
    Page<OrderRow> orders(AdminQuery query);
    OrderDetail order(String number);
    void deliver(String number, String target);
    Page<Booking> bookings(AdminQuery query);
    Booking booking(String number);
    void review(String number, String target, String remark);
    Page<Movement> ledger(AdminQuery query);
    void adjust(long admin, long id, Adjustment form);
}
