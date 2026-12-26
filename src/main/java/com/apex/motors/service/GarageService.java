package com.apex.motors.service;

import com.apex.motors.mapper.*;
import com.apex.motors.vo.GarageView;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class GarageService {
    private final FavoriteMapper favorites;
    private final UserMapper users;
    private final CarMapper cars;
    private final CarService catalog;

    public GarageService(FavoriteMapper favorites, UserMapper users, CarMapper cars, CarService catalog) {
        this.favorites = favorites;
        this.users = users;
        this.cars = cars;
        this.catalog = catalog;
    }

    public GarageView garage(int page, long userId) {
        if (page < 1) throw new IllegalArgumentException();
        var results = favorites.visibleCars(new com.baomidou.mybatisplus.extension.plugins.pagination.Page<>(page, 12), userId);
        return new GarageView(users.displayName(userId), catalog.cards(results.getRecords()), results);
    }

    public boolean contains(long userId, long carId) {
        return favorites.contains(userId, carId);
    }

    @Transactional
    public boolean add(long userId, long carId) {
        if (cars.visible(carId) == null) return false;
        favorites.add(userId, carId);
        return true;
    }

    public void remove(long userId, long carId) {
        favorites.remove(userId, carId);
    }
}
