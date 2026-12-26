package com.apex.motors.service;

import com.apex.motors.dto.admin.CatalogForms.*;
import com.apex.motors.entity.User;
import com.apex.motors.mapper.*;
import com.apex.motors.service.admin.*;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.transaction.annotation.Transactional;
import java.math.BigDecimal;
import java.util.UUID;
import static org.assertj.core.api.Assertions.*;

@SpringBootTest
@Transactional
class AdminServiceTest {
    @Autowired AdminCatalogService catalog;
    @Autowired AdminOperationsService operations;
    @Autowired UserMapper users;
    @Autowired CarMapper cars;
    @Autowired JdbcTemplate db;

    private long account(String role) {
        var user = new User();
        user.username = UUID.randomUUID().toString();
        user.passwordHash = new org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder().encode("test-password");
        user.role = role;
        users.insert(user);
        return user.id;
    }

    @Test
    void referencesAndTwoLevels() {
        assertThatThrownBy(() -> catalog.deleteBrand(1)).hasMessageContaining("已有车型");
        assertThatThrownBy(() -> catalog.deleteCategory(9)).hasMessageContaining("关联车型");
        assertThatThrownBy(() -> catalog.move(9, 9)).isInstanceOf(AdminException.class);
        assertThatThrownBy(() -> catalog.move(9, 8)).isInstanceOf(AdminException.class);
        assertThatThrownBy(() -> catalog.saveCategory(null, new CategoryForm("TEST", "子类", 9, 1)))
            .isInstanceOf(AdminException.class);
        catalog.categoryStatus(9, "DISABLED");
        assertThat(cars.visible(1)).isNull();
        catalog.categoryStatus(9, "ENABLED");
        assertThat(cars.visible(1)).isNotNull();
    }

    @Test
    void brandAndCategoryLifecycle() {
        String code = "brand_" + UUID.randomUUID().toString().substring(0, 8);
        catalog.saveBrand(null, new BrandForm(code, "新品牌", "New", "中国", "介绍", 1, null));
        long brand = db.queryForObject("SELECT id FROM brand WHERE code=?", Long.class, code);
        catalog.saveBrand(brand, new BrandForm("ignored", "已编辑", "", "中国", "", 2, null));
        assertThat(catalog.brand(brand).name).isEqualTo("已编辑");
        assertThat(catalog.brand(brand).description).isNull();
        catalog.brandStatus(brand, "DISABLED");
        assertThat(catalog.brand(brand).status).isEqualTo("DISABLED");
        catalog.deleteBrand(brand);
        catalog.saveCategory(null, new CategoryForm(code, "新分类", 1, 1));
        long child = db.queryForObject("SELECT id FROM category WHERE code=?", Long.class, code);
        catalog.move(child, 2);
        catalog.saveCategory(child, new CategoryForm(code, "新名称", 1, 3));
        assertThat(catalog.categories()).anyMatch(c -> c.id == child && c.parentId == 2 && c.name.equals("新名称"));
        catalog.deleteCategory(child);
        assertThat(catalog.categories()).noneMatch(c -> c.id == child);
    }

    @Test
    void stockAndVersionGuard() {
        long admin = account("ADMIN");
        var before = catalog.car(1).car();
        operations.adjust(admin, 1, new Adjustment(2, "补充库存"));
        assertThat(catalog.car(1).car().stock).isEqualTo(before.stock + 2);
        assertThatThrownBy(() -> catalog.sale(1, before.version, "OFF_SALE")).hasMessageContaining("刷新");
        assertThatThrownBy(() -> operations.adjust(admin, 1, new Adjustment(-100, "调整"))).hasMessageContaining("库存不足");
        assertThatThrownBy(() -> operations.adjust(admin, 1, new Adjustment(1, ""))).hasMessageContaining("原因");
        assertThatThrownBy(() -> operations.changeUser(admin, "DISABLED")).hasMessageContaining("普通用户");
        assertThatThrownBy(() -> operations.adjust(account("CUSTOMER"), 1, new Adjustment(1, "测试")))
            .isInstanceOf(AdminException.class);
    }

    @Test
    void editingKeepsHistoricalSnapshot() {
        long user = account("CUSTOMER");
        String number = UUID.randomUUID().toString();
        db.update("INSERT INTO sales_order(order_no,user_id,total_amount,contact_name,contact_phone,status) VALUES(?,?,100,'测试','1234567','PAID')", number, user);
        db.update("""
            INSERT INTO sales_order_item(order_id,car_id,sku_snapshot,brand_snapshot,car_name_snapshot,unit_price,quantity,line_amount)
            SELECT id,1,'SKU','旧品牌','旧车型',100,1,100 FROM sales_order WHERE order_no=?
            """, number);
        var car = catalog.car(1).car();
        catalog.saveCar(1L, new CarForm(car.sku, "新车型", 1, 9, BigDecimal.TEN, "HYBRID",
            null, null, 1, true, null, null, null, null, null, null, null, car.version));
        assertThat(operations.order(number).detail().items().getFirst().name()).isEqualTo("旧车型");
        assertThat(operations.order(number).detail().order().totalAmount()).isEqualByComparingTo("100");
        operations.deliver(number, "PROCESSING");
        operations.deliver(number, "COMPLETED");
        assertThatThrownBy(() -> operations.deliver(number, "COMPLETED")).isInstanceOf(AdminException.class);
        assertThat(operations.order(number).detail().order().completedAt()).isNotNull();
    }

    @Test
    void appointmentReviewIsOneWay() {
        long user = account("CUSTOMER");
        String number = UUID.randomUUID().toString();
        db.update("""
            INSERT INTO appointment(appointment_no,user_id,car_id,store_name,appointment_time,contact_name,contact_phone)
            VALUES(?,?,1,'展厅','2035-01-01 12:00:00','测试','1234567')
            """, number, user);
        operations.review(number, "CONFIRMED", "已联系");
        assertThatThrownBy(() -> operations.review(number, "REJECTED", "改动")).isInstanceOf(AdminException.class);
        assertThat(operations.booking(number).remark()).isEqualTo("已联系");
        String rejected = UUID.randomUUID().toString();
        db.update("""
            INSERT INTO appointment(appointment_no,user_id,car_id,store_name,appointment_time,contact_name,contact_phone)
            VALUES(?,?,1,'展厅','2035-01-02 12:00:00','测试','1234567')
            """, rejected, user);
        operations.review(rejected, "REJECTED", "无法安排");
        assertThat(operations.booking(rejected).status()).isEqualTo("REJECTED");
    }
}
