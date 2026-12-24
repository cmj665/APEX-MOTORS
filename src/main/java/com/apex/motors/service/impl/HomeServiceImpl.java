package com.apex.motors.service.impl;

import com.apex.motors.dto.HomeQuery;
import com.apex.motors.entity.Car;
import com.apex.motors.mapper.CarMapper;
import com.apex.motors.service.HomeService;
import com.apex.motors.vo.HomeView;
import com.baomidou.mybatisplus.core.conditions.query.QueryWrapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Service;
import java.util.LinkedHashMap;

@Service
public class HomeServiceImpl implements HomeService {
    private final CarMapper cars;
    private final JdbcTemplate jdbc;
    public HomeServiceImpl(CarMapper cars, JdbcTemplate jdbc) { this.cars = cars; this.jdbc = jdbc; }

    public HomeView load(HomeQuery query) {
        var brands = new LinkedHashMap<Long,String>();
        jdbc.query("select id,name_en from brand where status='ENABLED' order by sort_order,id",
            rs -> { brands.put(rs.getLong(1), rs.getString(2)); });
        if (brands.isEmpty()) return new HomeView(java.util.List.of(), java.util.List.of(), query.page(), 0);
        var page = cars.selectPage(new Page<>(query.page(), 6),
            new QueryWrapper<Car>().eq("status","ON_SALE").in("brand_id", brands.keySet()).orderByAsc("sort_order","id"));
        var cards = page.getRecords().stream().map(c -> new HomeView.Card(c.id, brands.get(c.brandId),
            c.name, c.coverImage, c.price.movePointLeft(4).stripTrailingZeros())).toList();
        return new HomeView(cards, java.util.List.copyOf(brands.values()), query.page(), page.getPages());
    }
}
