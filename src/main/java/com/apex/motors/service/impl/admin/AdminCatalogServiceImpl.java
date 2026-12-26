package com.apex.motors.service.impl.admin;

import com.apex.motors.dto.admin.AdminQuery;
import com.apex.motors.dto.admin.CatalogForms.*;
import com.apex.motors.entity.*;
import com.apex.motors.mapper.*;
import com.apex.motors.mapper.admin.AdminCatalogMapper;
import com.apex.motors.service.admin.AdminCatalogService;
import com.apex.motors.vo.admin.AdminView.*;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import java.net.URI;
import java.util.*;
import static com.apex.motors.service.admin.AdminException.*;

@Service
public class AdminCatalogServiceImpl implements AdminCatalogService {
    private final AdminCatalogMapper admin;
    private final BrandMapper brands;
    private final CarMapper cars;
    private final ImageStorage storage;

    public AdminCatalogServiceImpl(AdminCatalogMapper admin, BrandMapper brands, CarMapper cars, ImageStorage storage) {
        this.admin = admin;
        this.brands = brands;
        this.cars = cars;
        this.storage = storage;
    }

    public Page<BrandRow> brands(AdminQuery query) {
        return admin.brands(query.pagination("ENABLED", "DISABLED"), query, query.keyword());
    }

    public Brand brand(long id) {
        return found(brands.selectById(id));
    }

    @Transactional
    public void saveBrand(Long id, BrandForm form) {
        var brand = id == null ? new Brand() : found(admin.lockBrand(id));
        if (id == null) {
            brand.code = text(form.code(), 30, "品牌编码");
            require(brand.code.matches("[a-z0-9_-]+"), "品牌编码仅支持小写字母、数字、下划线和短横线");
        }
        brand.name = text(form.name(), 50, "品牌名称");
        brand.nameEn = optional(form.nameEn(), 50);
        brand.country = text(form.country(), 50, "所属国家");
        brand.description = optional(form.description(), 1000);
        brand.sortOrder = sort(form.sortOrder());
        if (form.logo() != null && !form.logo().isEmpty()) brand.logoPath = storage.save(form.logo());
        if (id == null) brands.insert(brand);
        else brands.updateById(brand);
    }

    @Transactional
    public void brandStatus(long id, String status) {
        var brand = found(admin.lockBrand(id));
        brand.status = status(status);
        brands.updateById(brand);
    }

    @Transactional
    public void deleteBrand(long id) {
        found(admin.lockBrand(id));
        check(admin.brandUsage(id) == 0, "品牌已有车型，不能删除");
        brands.deleteById(id);
    }

    public List<Category> categories() {
        return admin.categories();
    }

    @Transactional
    public void saveCategory(Long id, CategoryForm form) {
        var item = id == null ? new Category() : found(admin.lockCategory(id));
        if (id == null) {
            item.code = text(form.code(), 40, "分类编码");
            require(item.code.matches("[a-zA-Z0-9_-]+"), "分类编码无效");
            item.parentId = form.parentId();
            item.level = item.parentId == 0 ? 1 : 2;
            if (item.level == 2) parent(item.parentId);
        }
        item.name = text(form.name(), 50, "分类名称");
        item.sortOrder = sort(form.sortOrder());
        if (id == null) admin.insertCategory(item);
        else admin.updateCategory(item);
    }

    private void parent(long id) {
        var parent = found(admin.lockCategory(id));
        require(parent.level == 1 && parent.parentId == 0 && "ENABLED".equals(parent.status), "请选择启用的一级分类");
    }

    @Transactional
    public void move(long id, long parentId) {
        var item = found(admin.lockCategory(id));
        require(item.level == 2 && id != parentId, "只能调整二级分类归属");
        parent(parentId);
        item.parentId = parentId;
        admin.updateCategory(item);
    }

    @Transactional
    public void categoryStatus(long id, String status) {
        var item = found(admin.lockCategory(id));
        item.status = status(status);
        if (item.level == 2 && "ENABLED".equals(status)) parent(item.parentId);
        admin.updateCategory(item);
    }

    @Transactional
    public void deleteCategory(long id) {
        found(admin.lockCategory(id));
        check(admin.categoryUsage(id) == 0, "分类存在子分类或关联车型，不能删除");
        admin.deleteCategory(id);
    }

    public Catalog catalog() {
        return new Catalog(brands.selectList(new com.baomidou.mybatisplus.core.conditions.query.QueryWrapper<Brand>()
            .orderByAsc("sort_order", "id")), categories());
    }

    public Page<Vehicle> cars(AdminQuery query) {
        return admin.vehicles(query.pagination("DRAFT", "ON_SALE", "OFF_SALE"), query, query.keyword());
    }

    @Transactional(readOnly = true)
    public VehicleDetail car(long id) {
        return new VehicleDetail(found(cars.selectById(id)), cars.images(id), cars.specs(id));
    }

    private Car current(long id, Integer version) {
        var car = found(admin.lockCar(id));
        check(car.version.equals(version), "车型已更新，请刷新后再提交");
        return car;
    }

    private void associations(long brandId, long categoryId) {
        var brand = found(admin.lockBrand(brandId));
        var category = found(admin.lockCategory(categoryId));
        require("ENABLED".equals(brand.status) && category.level == 2 && "ENABLED".equals(category.status),
            "请选择启用的品牌和二级分类");
        parent(category.parentId);
    }

    @Transactional
    public long saveCar(Long id, CarForm form) {
        var car = id == null ? new Car() : current(id, form.version());
        if (id == null) {
            car.sku = text(form.sku(), 40, "车型编码");
            require(car.sku.matches("[a-zA-Z0-9_-]+"), "车型编码无效");
            car.status = "DRAFT";
        }
        associations(form.brandId(), form.categoryId());
        car.brandId = form.brandId();
        car.categoryId = form.categoryId();
        car.name = text(form.name(), 100, "车型名称");
        require(form.price() != null && form.price().signum() > 0 && form.price().scale() <= 2
            && form.price().compareTo(new java.math.BigDecimal("999999999999.99")) <= 0, "请输入有效价格，最多两位小数");
        if (car.price != null && car.price.compareTo(form.price()) != 0) {
            car.priceNote = "商城自定义参考价";
        }
        car.price = form.price();
        require(form.powerType() != null && Set.of("GASOLINE", "HYBRID", "ELECTRIC").contains(form.powerType()), "动力类型无效");
        car.powerType = form.powerType();
        car.summary = optional(form.summary(), 255);
        car.description = optional(form.description(), 10000);
        car.sortOrder = sort(form.sortOrder());
        car.recommended = Boolean.TRUE.equals(form.recommended());
        car.maxPowerPs = positive(form.maxPowerPs());
        car.maxPowerKw = positive(form.maxPowerKw());
        car.maxTorqueNm = positive(form.maxTorqueNm());
        car.topSpeedKmh = positive(form.topSpeedKmh());
        car.driveType = optional(form.driveType(), 30);
        car.seats = positive(form.seats());
        require(car.seats == null || car.seats <= 255, "座位数超出范围");
        car.acceleration0100 = form.acceleration0100();
        require(car.acceleration0100 == null || car.acceleration0100.signum() > 0
            && car.acceleration0100.scale() <= 1 && car.acceleration0100.compareTo(java.math.BigDecimal.valueOf(1000)) < 0,
            "加速时间须为正数，最多一位小数");
        if (id == null) cars.insert(car);
        else check(admin.editCar(car) == 1, "车型版本冲突");
        return car.id;
    }

    @Transactional
    public void sale(long id, int version, String status) {
        var car = current(id, version);
        if ("ON_SALE".equals(status)) {
            associations(car.brandId, car.categoryId);
            check(car.coverImage != null && !car.coverImage.isBlank(), "请先设置封面");
        } else {
            require("OFF_SALE".equals(status) && "ON_SALE".equals(car.status), "上架状态无效");
        }
        check(!status.equals(car.status), "车型状态已变化");
        car.status = status;
        check(admin.changeSale(car) == 1, "车型版本冲突");
    }

    @Transactional
    public void image(long carId, Long imageId, ImageForm form) {
        var car = current(carId, form.version());
        var image = imageId == null ? new CarImage() : cars.images(carId).stream()
            .filter(i -> i.id.equals(imageId)).findFirst().orElseThrow(() -> new IllegalArgumentException());
        image.carId = carId;
        image.altText = optional(form.altText(), 100);
        image.viewType = text(form.viewType(), 20, "视角");
        require(Set.of("FRONT","SIDE","REAR","INTERIOR","DETAIL","COVER").contains(image.viewType), "视角无效");
        image.sortOrder = sort(form.sortOrder());
        image.sourceType = text(form.sourceType(), 30, "来源类别");
        require(Set.of("OFFICIAL_MEDIA","OFFICIAL_WEBSITE","OFFICIAL_NEWS","LICENSED_THIRD_PARTY",
            "WIKIMEDIA","AI_GENERATED","SELF_CREATED").contains(image.sourceType), "来源类别无效");
        image.sourceUrl = optional(form.sourceUrl(), 500);
        if (image.sourceUrl != null) {
            var url = URI.create(image.sourceUrl);
            require(url.getHost() != null && url.getUserInfo() == null &&
                ("https".equalsIgnoreCase(url.getScheme()) || "http".equalsIgnoreCase(url.getScheme())), "来源网址无效");
        } else require(Set.of("AI_GENERATED","SELF_CREATED").contains(image.sourceType), "请填写来源页面");
        image.author = optional(form.author(), 100);
        image.license = text(form.license(), 100, "许可类型");
        if (image.sourceType.startsWith("OFFICIAL_")) {
            image.license = "官方公开素材，未获商用授权";
        } else {
            require(!image.license.matches("(?i).*(商用授权|商业授权|commercial|官方授权).*"), "请填写可核验的许可条款");
        }
        if (imageId == null) {
            image.imagePath = storage.save(form.file());
            admin.addImage(image);
        } else admin.editImage(image);
        if (Boolean.TRUE.equals(form.cover()) || car.coverImage == null) car.coverImage = image.imagePath;
        check(admin.updateGallery(car) == 1, "车型版本冲突");
    }

    @Transactional
    public void deleteImage(long carId, long imageId, int version) {
        var car = current(carId, version);
        var image = cars.images(carId).stream().filter(i -> i.id == imageId).findFirst()
            .orElseThrow(() -> new IllegalArgumentException());
        if (image.imagePath.equals(car.coverImage)) {
            check(!"ON_SALE".equals(car.status), "在售车型请先切换封面");
            car.coverImage = null;
        }
        check(admin.deleteImage(carId, imageId) == 1, "图片不存在");
        check(admin.updateGallery(car) == 1, "车型版本冲突");
    }

    @Transactional
    public void spec(long carId, Long specId, SpecForm form) {
        var car = current(carId, form.version());
        var spec = new CarSpec();
        spec.id = specId;
        spec.carId = carId;
        spec.groupName = text(form.groupName(), 40, "规格组");
        spec.specLabel = text(form.specLabel(), 60, "规格名称");
        spec.specValue = text(form.specValue(), 100, "规格值");
        spec.unit = optional(form.unit(), 20);
        spec.remarks = optional(form.remarks(), 200);
        spec.sortOrder = sort(form.sortOrder());
        if (specId == null) {
            spec.specKey = text(form.specKey(), 50, "规格键");
            require(spec.specKey.matches("[A-Z0-9_]+"), "规格键须为大写字母、数字或下划线");
            admin.addSpec(spec);
        } else {
            check(cars.specs(carId).stream().anyMatch(s -> s.id.equals(specId)), "规格不存在");
            admin.editSpec(spec);
        }
        check(admin.updateGallery(car) == 1, "车型版本冲突");
    }

    @Transactional
    public void deleteSpec(long carId, long specId, int version) {
        var car = current(carId, version);
        check(admin.deleteSpec(carId, specId) == 1, "规格不存在");
        check(admin.updateGallery(car) == 1, "车型版本冲突");
    }

    private String status(String status) {
        require(Set.of("ENABLED", "DISABLED").contains(status), "状态无效");
        return status;
    }

    private int sort(int number) {
        require(number >= 0, "排序不能为负数");
        return number;
    }

    private Integer positive(Integer number) {
        require(number == null || number > 0, "性能参数须为正数，未知请留空");
        return number;
    }

    private String optional(String value, int length) {
        return value == null || value.isBlank() ? null : text(value, length, "文本");
    }

    private String text(String value, int length, String label) {
        require(value != null && !value.isBlank() && value.strip().length() <= length,
            label + "不能为空，最多 " + length + " 字");
        return value.strip();
    }
}
