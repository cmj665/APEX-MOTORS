package com.apex.motors.mapper;

import org.apache.ibatis.annotations.*;
import java.math.BigDecimal;

public interface StockMapper {
    record Vehicle(long id, String sku, String brand, String name, String cover, BigDecimal price, int stock) {}

    @Select("SELECT c.id,c.sku,b.name AS brand,c.name AS car_name,c.cover_image,c.price,c.stock "
        + CarMapper.AVAILABLE + " AND c.id=#{id} FOR UPDATE OF c")
    Vehicle lockVisible(long id);

    @Update("""
        UPDATE car SET stock=stock-#{quantity}, version=version+1
        WHERE id=#{id} AND status='ON_SALE' AND stock>=#{quantity}
        """)
    int deduct(@Param("id") long id, @Param("quantity") int quantity);

    @Update("UPDATE car SET stock=stock+#{quantity}, version=version+1 WHERE id=#{id}")
    int restore(@Param("id") long id, @Param("quantity") int quantity);

    @Insert("""
        INSERT INTO stock_log(car_id,change_qty,change_type,ref_order_no,stock_before,stock_after,operator_id)
        SELECT c.id,#{change},#{type},#{number},c.stock-#{change},c.stock,o.user_id
        FROM car c LEFT JOIN sales_order o ON o.order_no=#{number} WHERE c.id=#{id}
        """)
    void log(@Param("id") long id, @Param("change") int change, @Param("type") String type,
             @Param("number") String number);
}
