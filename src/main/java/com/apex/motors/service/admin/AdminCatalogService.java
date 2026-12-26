package com.apex.motors.service.admin;

import com.apex.motors.dto.admin.AdminQuery;
import com.apex.motors.dto.admin.CatalogForms.*;
import com.apex.motors.entity.*;
import com.apex.motors.vo.admin.AdminView.*;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import java.util.List;

public interface AdminCatalogService {
    Page<BrandRow> brands(AdminQuery query);
    Brand brand(long id);
    void saveBrand(Long id, BrandForm form);
    void brandStatus(long id, String status);
    void deleteBrand(long id);
    List<Category> categories();
    void saveCategory(Long id, CategoryForm form);
    void move(long id, long parentId);
    void categoryStatus(long id, String status);
    void deleteCategory(long id);
    Catalog catalog();
    Page<Vehicle> cars(AdminQuery query);
    VehicleDetail car(long id);
    long saveCar(Long id, CarForm form);
    void sale(long id, int version, String status);
    void image(long carId, Long imageId, ImageForm form);
    void deleteImage(long carId, long imageId, int version);
    void spec(long carId, Long specId, SpecForm form);
    void deleteSpec(long carId, long specId, int version);
}
