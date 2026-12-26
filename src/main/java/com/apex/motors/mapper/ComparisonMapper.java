package com.apex.motors.mapper;

import java.util.List;
import org.apache.ibatis.annotations.Delete;
import org.apache.ibatis.annotations.Insert;
import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.annotations.Select;

public interface ComparisonMapper {
    @Select("SELECT car_id FROM comparison_item WHERE user_id=#{userId} ORDER BY id")
    List<Long> selected(long userId);

    @Insert("INSERT INTO comparison_item(user_id, car_id) VALUES(#{userId}, #{carId})")
    void add(@Param("userId") long userId, @Param("carId") long carId);

    @Delete("DELETE FROM comparison_item WHERE user_id=#{userId} AND car_id=#{carId}")
    void remove(@Param("userId") long userId, @Param("carId") long carId);

    @Delete("DELETE FROM comparison_item WHERE user_id=#{userId}")
    void clear(long userId);
}
