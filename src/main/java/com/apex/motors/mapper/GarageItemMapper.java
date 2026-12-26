package com.apex.motors.mapper;

import com.apex.motors.entity.GarageItem;
import org.apache.ibatis.annotations.*;
import java.math.BigDecimal;
import java.util.List;

public interface GarageItemMapper {
    // 同一账号的清单写操作串行执行，连第一条记录也受保护。
    @Select("SELECT id FROM `user` WHERE id=#{userId} AND status='ENABLED' AND role='CUSTOMER' FOR UPDATE")
    Long lockOwner(long userId);

    @Select("""
        SELECT id, user_id, car_id, quantity, version FROM garage_item
        WHERE user_id=#{userId} ORDER BY id FOR UPDATE
        """)
    List<GarageItem> items(long userId);

    @Insert("INSERT INTO garage_item(user_id, car_id, quantity) VALUES(#{userId}, #{carId}, 1)")
    void insert(@Param("userId") long userId, @Param("carId") long carId);

    @Update("""
        UPDATE garage_item SET quantity=#{quantity}, version=version+1
        WHERE id=#{id} AND user_id=#{userId} AND version=#{version}
        """)
    int update(GarageItem item);

    @Delete("DELETE FROM garage_item WHERE id=#{id} AND user_id=#{userId} AND version=#{version}")
    int remove(GarageItem item);

    record Row(long id, long carId, String name, String cover, BigDecimal price, int stock,
               int quantity, int version, boolean available) {}

    @Select("""
        SELECT g.id, g.car_id, c.name, c.cover_image, c.price, COALESCE(c.stock,0), g.quantity, g.version,
               COALESCE(c.status='ON_SALE' AND b.status='ENABLED' AND k.level=2
                    AND k.status='ENABLED' AND p.level=1 AND p.status='ENABLED', 0)
        FROM garage_item g
        LEFT JOIN car c ON c.id=g.car_id
        LEFT JOIN brand b ON b.id=c.brand_id
        LEFT JOIN category k ON k.id=c.category_id
        LEFT JOIN category p ON p.id=k.parent_id
        WHERE g.user_id=#{userId} ORDER BY g.id DESC
        """)
    List<Row> rows(long userId);
}
