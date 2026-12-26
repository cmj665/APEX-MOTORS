package com.apex.motors.mapper;

import com.apex.motors.entity.Car;
import com.apex.motors.entity.Favorite;
import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import org.apache.ibatis.annotations.*;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;

public interface FavoriteMapper extends BaseMapper<Favorite> {
    @Insert("""
        INSERT INTO favorite(user_id, car_id) VALUES(#{userId}, #{carId})
        ON DUPLICATE KEY UPDATE id=id
        """)
    void add(@Param("userId") long userId, @Param("carId") long carId);

    @Delete("DELETE FROM favorite WHERE user_id=#{userId} AND car_id=#{carId}")
    int remove(@Param("userId") long userId, @Param("carId") long carId);

    @Select("SELECT EXISTS(SELECT 1 FROM favorite WHERE user_id=#{userId} AND car_id=#{carId})")
    boolean contains(@Param("userId") long userId, @Param("carId") long carId);

    @Select(CarMapper.CARD_FIELDS +
        " JOIN favorite f ON f.car_id=c.id AND f.user_id=#{userId} " +
        CarMapper.ACTIVE_JOINS + " ORDER BY f.id DESC")
    Page<Car> visibleCars(Page<Car> page, long userId);
}
