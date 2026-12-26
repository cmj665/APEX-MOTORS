package com.apex.motors.service.impl;

import com.apex.motors.dto.HomeQuery;
import com.apex.motors.entity.Car;
import com.apex.motors.mapper.CarMapper;
import com.apex.motors.service.HomeService;
import com.apex.motors.vo.HomeView;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.apex.motors.mapper.BrandMapper;
import com.apex.motors.entity.Brand;
import com.apex.motors.vo.CarView;
import com.baomidou.mybatisplus.core.conditions.query.QueryWrapper;
import java.util.List;
import java.util.Map;
import org.springframework.stereotype.Service;
import java.util.LinkedHashMap;

@Service
public class HomeServiceImpl implements HomeService {
    private final CarMapper cars;
    private final BrandMapper brands;

    public HomeServiceImpl(CarMapper cars, BrandMapper brands) {
        this.cars = cars;
        this.brands = brands;
    }

    public HomeView load(HomeQuery query) {
        var names = new LinkedHashMap<Long, String>();
        for (var brand : brands.selectList(new QueryWrapper<Brand>().eq("status", "ENABLED")
                .orderByAsc("sort_order", "id"))) {
            names.put(brand.id, brand.nameEn == null || brand.nameEn.isBlank() ? brand.name : brand.nameEn);
        }
        var page = cars.recommended(new Page<>(query.page(), 4));
        var categories = cars.categories().stream()
            .map(c -> new CarView.Option(c.id, c.name, c.parentId)).toList();
        return new HomeView(cards(page.getRecords(), names), List.copyOf(names.values()),
            cards(cars.latest(), names), categories, query.page(), page.getPages());
    }

    private List<HomeView.Card> cards(List<Car> cars, Map<Long, String> names) {
        return cars.stream().map(c -> new HomeView.Card(c.id, names.get(c.brandId), c.name,
            c.coverImage, c.price.movePointLeft(4).stripTrailingZeros(), c.stock)).toList();
    }
}
