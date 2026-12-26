package com.apex.motors.mapper;

import org.apache.ibatis.annotations.*;
import java.math.BigDecimal;

public interface StockMapper {
    record Vehicle(long id, String sku, String brand, String name, String cover, BigDecimal price, int stock) {}

    @Select("""
        SELECT c.id,c.sku,b.name AS brand,c.name AS car_name,c.cover_image,c.price,c.stock
        FROM car c JOIN brand b ON b.id=c.brand_id AND b.status='ENABLED'
        JOIN category k ON k.id=c.category_id AND k.level=2
        WHERE c.id=#{id} AND c.status='ON_SALE' FOR UPDATE OF c
        """)
    Vehicle lockVisible(long id);

    @Update("""
        UPDATE car SET stock=stock-#{quantity}, version=version+1
        WHERE id=#{id} AND status='ON_SALE' AND stock>=#{quantity}
        """)
    int deduct(@Param("id") long id, @Param("quantity") int quantity);

    @Update("UPDATE car SET stock=stock+#{quantity}, version=version+1 WHERE id=#{id}")
    int restore(@Param("id") long id, @Param("quantity") int quantity);

    @Insert("""
        INSERT INTO stock_log(car_id,change_qty,change_type,ref_order_no)
        VALUES(#{id},#{change},#{type},#{number})
        """)
    void log(@Param("id") long id, @Param("change") int change, @Param("type") String type,
             @Param("number") String number);
}
