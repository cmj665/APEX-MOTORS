package com.apex.motors.mapper;

import com.apex.motors.entity.*;
import com.apex.motors.dto.CarQuery;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import org.apache.ibatis.annotations.*;
import java.util.List;
import com.baomidou.mybatisplus.core.mapper.BaseMapper;
public interface CarMapper extends BaseMapper<Car> {
    String ACTIVE_JOINS = """
        JOIN brand b ON b.id=c.brand_id AND b.status='ENABLED'
        JOIN category k ON k.id=c.category_id AND k.level=2 AND k.status='ENABLED'
        JOIN category p ON p.id=k.parent_id AND p.level=1 AND p.status='ENABLED'
        WHERE c.status='ON_SALE'
        """;
    String AVAILABLE = "FROM car c " + ACTIVE_JOINS;
    String CARD_FIELDS = """
        SELECT c.*, c.acceleration_0_100 AS acceleration0100,
               CONCAT_WS(' ', power.spec_value, power.unit) AS original_power
        FROM car c
        LEFT JOIN car_spec power ON power.car_id=c.id AND power.spec_key='POWER_ORIGINAL'
        """;
    String VISIBLE = CARD_FIELDS + ACTIVE_JOINS;

    record DriveOption(long id, String label) {}

    @Select("SELECT c.id, CONCAT(b.name, ' · ', c.name) AS label " + AVAILABLE + " ORDER BY b.sort_order,c.sort_order,c.id")
    List<DriveOption> driveOptions();

    @Select(VISIBLE + " ORDER BY c.created_at DESC,c.id DESC LIMIT 4")
    List<Car> latest();

    @Select("SELECT DISTINCT s.spec_value " + "FROM car_spec s JOIN car c ON c.id=s.car_id " + ACTIVE_JOINS +
        " AND s.spec_key='BODY_TYPE' ORDER BY s.spec_value")
    List<String> bodyTypes();

    @Select(VISIBLE + " AND c.recommended=1 ORDER BY c.sort_order,c.id")
    Page<Car> recommended(Page<Car> page);

    @Select("""
        <script>
        """ + VISIBLE + """
        <if test="filter.brandId != null">AND b.id=#{filter.brandId}</if>
        <if test="filter.parentId != null">AND k.parent_id=#{filter.parentId}</if>
        <if test="filter.categoryId != null">AND k.id=#{filter.categoryId}</if>
        <if test="filter.powerType != ''">AND c.power_type=#{filter.powerType}</if>
        <if test="filter.bodyType != ''">
          AND EXISTS (SELECT 1 FROM car_spec s WHERE s.car_id=c.id AND s.spec_key='BODY_TYPE'
            AND s.spec_value=#{filter.bodyType})
        </if>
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
          <when test="filter.sort == 'power'">
            COALESCE(c.max_power_ps, c.max_power_kw / 0.73549875,
              CASE
                WHEN REPLACE(power.spec_value,',','') NOT REGEXP '^[0-9]{1,9}([.][0-9]{1,3})?$' THEN NULL
                WHEN UPPER(power.unit) IN ('CV','PS') THEN CAST(REPLACE(power.spec_value,',','') AS DECIMAL(12,3))
                WHEN UPPER(power.unit)='HP' THEN CAST(REPLACE(power.spec_value,',','') AS DECIMAL(12,3)) * 0.745699872 / 0.73549875
              END) DESC
          </when>
          <when test="filter.sort == 'newest'">c.created_at DESC, c.id DESC</when>
          <when test="filter.sort == 'speed'">c.top_speed_kmh DESC</when>
          <otherwise>c.sort_order ASC</otherwise>
        </choose>
        <if test="filter.sort != 'newest'">, c.id ASC</if>
        </script>
        """)
    Page<Car> search(Page<Car> page, @Param("filter") CarQuery filter, @Param("keyword") String keyword);

    @Select("""
        <script>
        """ + VISIBLE + """
        AND c.id IN <foreach collection="ids" item="id" open="(" separator="," close=")">#{id}</foreach>
        </script>
        """)
    List<Car> visibleBatch(@Param("ids") List<Long> ids);

    @Select("""
        <script>
        SELECT * FROM car_spec WHERE car_id IN
        <foreach collection="ids" item="id" open="(" separator="," close=")">#{id}</foreach>
        ORDER BY sort_order,id
        </script>
        """)
    List<CarSpec> specsBatch(@Param("ids") List<Long> ids);

    @Select(VISIBLE + " AND c.id=#{id}")
    Car visible(long id);

    @Select(VISIBLE + """
        AND c.id != #{id} AND (c.brand_id=#{brandId} OR c.category_id=#{categoryId})
        ORDER BY c.brand_id=#{brandId} DESC, c.sort_order, c.id LIMIT 3
        """)
    List<Car> related(Car car);

    @Select("""
        SELECT k.id,k.parent_id,k.name,k.level FROM category k
        WHERE k.status='ENABLED' AND (k.level=1 OR EXISTS(
            SELECT 1 FROM category p WHERE p.id=k.parent_id AND p.level=1 AND p.status='ENABLED'))
        ORDER BY k.sort_order,k.id
        """)
    List<Category> categories();

    @Select("SELECT * FROM car_image WHERE car_id=#{id} ORDER BY sort_order,id")
    List<CarImage> images(long id);

    @Select("SELECT * FROM car_spec WHERE car_id=#{id} ORDER BY sort_order,id")
    List<CarSpec> specs(long id);
}
