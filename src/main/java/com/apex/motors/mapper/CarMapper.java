package com.apex.motors.mapper;

import com.apex.motors.entity.*;
import com.apex.motors.dto.CarQuery;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import org.apache.ibatis.annotations.*;
import java.util.List;
import com.baomidou.mybatisplus.core.mapper.BaseMapper;
public interface CarMapper extends BaseMapper<Car> {
    String VISIBLE = """
        SELECT c.*, c.acceleration_0_100 AS acceleration0100 FROM car c
        JOIN brand b ON b.id=c.brand_id AND b.status='ENABLED'
        JOIN category k ON k.id=c.category_id AND k.level=2
        WHERE c.status='ON_SALE'
        """;

    @Select("""
        <script>
        """ + VISIBLE + """
        <if test="filter.brandId != null">AND b.id=#{filter.brandId}</if>
        <if test="filter.parentId != null">AND k.parent_id=#{filter.parentId}</if>
        <if test="filter.categoryId != null">AND k.id=#{filter.categoryId}</if>
        <if test="filter.powerType != ''">AND c.power_type=#{filter.powerType}</if>
        <if test="filter.minPrice != null">AND c.price &gt;= #{filter.minPrice}</if>
        <if test="filter.maxPrice != null">AND c.price &lt;= #{filter.maxPrice}</if>
        <if test="keyword != ''">
          AND (c.name LIKE #{keyword} ESCAPE '!' OR c.sku LIKE #{keyword} ESCAPE '!'
            OR b.name LIKE #{keyword} ESCAPE '!' OR b.name_en LIKE #{keyword} ESCAPE '!')
        </if>
        ORDER BY
        <choose>
          <when test="filter.sort == 'priceAsc'">c.price ASC</when>
          <when test="filter.sort == 'priceDesc'">c.price DESC</when>
          <when test="filter.sort == 'power'">c.max_power_ps DESC</when>
          <when test="filter.sort == 'speed'">c.top_speed_kmh DESC</when>
          <otherwise>c.sort_order ASC</otherwise>
        </choose>, c.id ASC
        </script>
        """)
    Page<Car> search(Page<Car> page, @Param("filter") CarQuery filter, @Param("keyword") String keyword);

    @Select(VISIBLE + " AND c.id=#{id}")
    Car visible(long id);

    @Select(VISIBLE + """
        AND c.id != #{id} AND (c.brand_id=#{brandId} OR c.category_id=#{categoryId})
        ORDER BY c.brand_id=#{brandId} DESC, c.sort_order, c.id LIMIT 3
        """)
    List<Car> related(Car car);

    @Select("SELECT id,parent_id,name,level FROM category ORDER BY sort_order,id")
    List<Category> categories();

    @Select("SELECT * FROM car_image WHERE car_id=#{id} ORDER BY sort_order,id")
    List<CarImage> images(long id);

    @Select("SELECT * FROM car_spec WHERE car_id=#{id} ORDER BY sort_order,id")
    List<CarSpec> specs(long id);
}
