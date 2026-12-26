package com.apex.motors.service.impl;

import com.apex.motors.dto.CarQuery;
import com.apex.motors.entity.*;
import com.apex.motors.mapper.*;
import com.apex.motors.service.CarService;
import com.apex.motors.vo.CarView;
import com.baomidou.mybatisplus.core.conditions.query.QueryWrapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import org.springframework.stereotype.Service;
import org.springframework.web.util.UriComponentsBuilder;
import java.util.*;

@Service
public class CarServiceImpl implements CarService {
    private static final Map<String, String> POWER = Map.of(
        "GASOLINE", "燃油", "HYBRID", "混合动力", "ELECTRIC", "纯电");
    private final CarMapper cars;
    private final BrandMapper brands;

    public CarServiceImpl(CarMapper cars, BrandMapper brands) {
        this.cars = cars;
        this.brands = brands;
    }

    public CarView.Catalog catalog(CarQuery query) {
        var categories = cars.categories();
        var enabled = brands.selectList(new QueryWrapper<Brand>().eq("status", "ENABLED")
            .orderByAsc("sort_order", "id"));
        if ((!query.powerType().isEmpty() && !POWER.containsKey(query.powerType()))
                || !Set.of("default", "priceAsc", "priceDesc", "speed", "power", "newest").contains(query.sort())
                || (query.parentId() != null && categories.stream().noneMatch(c ->
                    c.level == 1 && c.id.equals(query.parentId())))
                || (query.categoryId() != null && categories.stream().noneMatch(c ->
                    c.level == 2 && c.id.equals(query.categoryId())
                    && (query.parentId() == null || c.parentId.equals(query.parentId()))))) {
            throw new IllegalArgumentException();
        }
        String keyword = query.q().replace("!", "!!").replace("%", "!%").replace("_", "!_");
        var page = cars.search(new Page<>(query.page(), query.size()),
            query, keyword.isEmpty() ? "" : "%" + keyword + "%");
        var cards = page.getRecords().stream().map(c -> card(c, enabled, categories)).toList();
        var options = enabled.stream().map(b -> new CarView.Option(b.id, b.name, 0)).toList();
        var groups = categories.stream().map(c -> new CarView.Option(c.id, c.name, c.parentId)).toList();
        return new CarView.Catalog(cards, options, groups, cars.bodyTypes(), page.getTotal(), page.getPages(), pageUrl(query));
    }

    private String pageUrl(CarQuery query) {
        return UriComponentsBuilder.fromPath("/cars")
            .queryParam("q", "{keyword}")
            .queryParamIfPresent("brandId", Optional.ofNullable(query.brandId()))
            .queryParamIfPresent("parentId", Optional.ofNullable(query.parentId()))
            .queryParamIfPresent("categoryId", Optional.ofNullable(query.categoryId()))
            .queryParamIfPresent("minPrice", Optional.ofNullable(query.minPrice()))
            .queryParamIfPresent("maxPrice", Optional.ofNullable(query.maxPrice()))
            .queryParam("bodyType", "{body}")
            .queryParam("powerType", query.powerType()).queryParam("sort", query.sort())
            .queryParam("size", query.size()).encode().buildAndExpand(query.q(), query.bodyType()).toUriString();
    }

    public List<CarView> cards(List<Car> items) {
        if (items.isEmpty()) return List.of();
        var names = brands.selectList(new QueryWrapper<Brand>().eq("status", "ENABLED"));
        var categories = cars.categories();
        return items.stream().map(c -> card(c, names, categories)).toList();
    }

    private CarView card(Car car, List<Brand> brands, List<Category> categories) {
        var brand = brands.stream().filter(b -> b.id.equals(car.brandId)).findFirst().orElseThrow();
        var category = categories.stream().filter(c -> c.id.equals(car.categoryId)).findFirst().orElseThrow();
        var parent = categories.stream().filter(c -> c.id.equals(category.parentId)).findFirst().orElseThrow();
        String power = car.maxPowerPs != null ? car.maxPowerPs + " PS" :
            car.originalPower != null && !car.originalPower.isBlank() ? car.originalPower :
            car.maxPowerKw != null ? car.maxPowerKw + " kW" : "功率暂无数据";
        return new CarView(car.id, car.name, brand.name, parent.name + " / " + category.name,
            car.sku, power, car.coverImage,
            POWER.get(car.powerType), car.price, car.stock);
    }

    public Optional<CarView.Detail> detail(long id) {
        Car car = cars.visible(id);
        if (car == null) return Optional.empty();
        var brand = brands.selectById(car.brandId);
        var categories = cars.categories();
        var related = cars.related(car);
        var names = brands.selectList(new QueryWrapper<Brand>().eq("status", "ENABLED"));
        var photos = cars.images(id).stream().map(i -> new CarView.Photo(i.imagePath,
            i.altText, i.author, i.license, i.sourceUrl)).toList();
        var specs = new ArrayList<CarView.Spec>();
        specs.add(spec("最大功率", car.maxPowerPs, "PS"));
        specs.add(spec("最大功率", car.maxPowerKw, "kW"));
        specs.add(spec("最大扭矩", car.maxTorqueNm, "N·m"));
        specs.add(spec("0–100 km/h 加速", car.acceleration0100, "s"));
        specs.add(spec("最高车速", car.topSpeedKmh, "km/h"));
        specs.add(spec("驱动形式", car.driveType, ""));
        specs.add(spec("座位数", car.seats, "座"));
        for (var item : cars.specs(id)) {
            specs.add(new CarView.Spec(item.specLabel, item.specValue + " " +
                Objects.toString(item.unit, ""), item.remarks));
        }
        return Optional.of(new CarView.Detail(card(car, names, categories), car.summary, car.description,
            brand.description, photos, specs, related.stream().map(c -> card(c, names, categories)).toList()));
    }

    private CarView.Spec spec(String label, Object value, String unit) {
        return new CarView.Spec(label, value == null ? "暂无数据" : value + " " + unit, null);
    }
}
