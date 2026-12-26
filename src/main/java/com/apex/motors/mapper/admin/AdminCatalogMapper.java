package com.apex.motors.mapper.admin;

import com.apex.motors.dto.admin.AdminQuery;
import com.apex.motors.entity.*;
import com.apex.motors.vo.admin.AdminView.*;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import org.apache.ibatis.annotations.*;
import java.util.List;

public interface AdminCatalogMapper {
    @Select("""
        <script>
        SELECT b.id,b.code,b.name,b.country,b.logo_path,b.sort_order,b.status,
               (SELECT COUNT(*) FROM car c WHERE c.brand_id=b.id) AS cars
        FROM brand b WHERE (b.name LIKE #{key} ESCAPE '!' OR b.name_en LIKE #{key} ESCAPE '!'
              OR b.code LIKE #{key} ESCAPE '!')
        <if test="f.status != ''">AND b.status=#{f.status}</if>
        ORDER BY b.sort_order,b.id
        </script>
        """)
    Page<BrandRow> brands(Page<BrandRow> page, @Param("f") AdminQuery f, @Param("key") String key);

    @Select("SELECT * FROM category ORDER BY level,sort_order,id")
    List<Category> categories();

    @Select("SELECT * FROM category WHERE id=#{id} FOR UPDATE")
    Category lockCategory(long id);

    @Select("SELECT * FROM brand WHERE id=#{id} FOR UPDATE")
    Brand lockBrand(long id);

    @Select("SELECT COUNT(*) FROM car WHERE brand_id=#{id}")
    int brandUsage(long id);

    @Select("SELECT (SELECT COUNT(*) FROM car WHERE category_id=#{id}) + (SELECT COUNT(*) FROM category WHERE parent_id=#{id})")
    int categoryUsage(long id);

    @Insert("""
        INSERT INTO category(code,name,parent_id,level,sort_order) VALUES(#{code},#{name},#{parentId},#{level},#{sortOrder})
        """)
    void insertCategory(Category category);

    @Update("UPDATE category SET name=#{name},sort_order=#{sortOrder},parent_id=#{parentId},status=#{status} WHERE id=#{id}")
    void updateCategory(Category category);

    @Delete("DELETE FROM category WHERE id=#{id}")
    void deleteCategory(long id);

    String VEHICLES = """
        SELECT c.id,c.sku,c.name,b.name AS brand,k.name AS category,c.price,c.stock,c.status,c.version,c.recommended
        FROM car c LEFT JOIN brand b ON b.id=c.brand_id LEFT JOIN category k ON k.id=c.category_id
        """;

    @Select("""
        <script>
        """ + VEHICLES + """
        WHERE (c.name LIKE #{key} ESCAPE '!' OR c.sku LIKE #{key} ESCAPE '!')
        <if test="f.brandId != null">AND c.brand_id=#{f.brandId}</if>
        <if test="f.parentId != null">AND k.parent_id=#{f.parentId}</if>
        <if test="f.categoryId != null">AND c.category_id=#{f.categoryId}</if>
        <if test="f.status != ''">AND c.status=#{f.status}</if>
        <if test="f.stock == 'LOW'">AND c.stock BETWEEN 1 AND 2</if>
        <if test="f.stock == 'EMPTY'">AND c.stock=0</if>
        ORDER BY c.id DESC
        </script>
        """)
    Page<Vehicle> vehicles(Page<Vehicle> page, @Param("f") AdminQuery f, @Param("key") String key);

    @Select("SELECT c.*,c.acceleration_0_100 AS acceleration0100 FROM car c WHERE id=#{id} FOR UPDATE")
    Car lockCar(long id);

    @Update("""
        UPDATE car SET name=#{name},brand_id=#{brandId},category_id=#{categoryId},price=#{price},
        price_note=COALESCE(#{priceNote},price_note),
        power_type=#{powerType},summary=#{summary},description=#{description},sort_order=#{sortOrder},
        recommended=#{recommended},max_power_ps=#{maxPowerPs},max_power_kw=#{maxPowerKw},
        max_torque_nm=#{maxTorqueNm},top_speed_kmh=#{topSpeedKmh},acceleration_0_100=#{acceleration0100},
        drive_type=#{driveType},seats=#{seats},version=version+1 WHERE id=#{id} AND version=#{version}
        """)
    int editCar(Car car);

    @Update("UPDATE car SET status=#{status}, version=version+1 WHERE id=#{id} AND version=#{version}")
    int changeSale(Car car);

    @Update("UPDATE car SET cover_image=#{coverImage},version=version+1 WHERE id=#{id} AND version=#{version}")
    int updateGallery(Car car);

    @Insert("""
        INSERT INTO car_image(car_id,image_path,alt_text,view_type,sort_order,source_type,source_url,author,license)
        VALUES(#{carId},#{imagePath},#{altText},#{viewType},#{sortOrder},#{sourceType},#{sourceUrl},#{author},#{license})
        """)
    void addImage(CarImage image);

    @Update("""
        UPDATE car_image SET alt_text=#{altText},view_type=#{viewType},sort_order=#{sortOrder},source_type=#{sourceType},
        source_url=#{sourceUrl},author=#{author},license=#{license} WHERE car_id=#{carId} AND id=#{id}
        """)
    void editImage(CarImage image);

    @Delete("DELETE FROM car_image WHERE car_id=#{carId} AND id=#{id}")
    int deleteImage(@Param("carId") long carId, @Param("id") long id);

    @Insert("""
        INSERT INTO car_spec(car_id,group_name,spec_key,spec_label,spec_value,unit,sort_order,remarks)
        VALUES(#{carId},#{groupName},#{specKey},#{specLabel},#{specValue},#{unit},#{sortOrder},#{remarks})
        """)
    void addSpec(CarSpec spec);

    @Update("""
        UPDATE car_spec SET group_name=#{groupName},spec_label=#{specLabel},spec_value=#{specValue},
        unit=#{unit},sort_order=#{sortOrder},remarks=#{remarks} WHERE car_id=#{carId} AND id=#{id}
        """)
    void editSpec(CarSpec spec);

    @Delete("DELETE FROM car_spec WHERE car_id=#{carId} AND id=#{id}")
    int deleteSpec(@Param("carId") long carId, @Param("id") long id);
}
