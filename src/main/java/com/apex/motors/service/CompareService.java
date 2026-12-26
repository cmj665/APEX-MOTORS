package com.apex.motors.service;

import com.apex.motors.entity.Car;
import com.apex.motors.entity.CarSpec;
import com.apex.motors.mapper.CarMapper;
import com.apex.motors.vo.CarView;
import com.apex.motors.vo.Comparison;
import org.springframework.stereotype.Service;
import com.apex.motors.mapper.ComparisonMapper;
import com.apex.motors.mapper.UserMapper;
import org.springframework.transaction.annotation.Transactional;
import java.util.*;
import static org.springframework.http.HttpStatus.*;

@Service
public class CompareService {
    private final CarMapper cars;
    private final CarService catalog;
    private final ComparisonMapper comparisons;
    private final UserMapper users;

    public CompareService(CarMapper cars, CarService catalog, ComparisonMapper comparisons, UserMapper users) {
        this.cars = cars;
        this.catalog = catalog;
        this.comparisons = comparisons;
        this.users = users;
    }

    @Transactional
    public void add(long userId, long id) {
        lockCustomer(userId);
        if (id <= 0) throw new IllegalArgumentException();
        if (cars.visible(id) == null) throw new ShoppingException(NOT_FOUND, "车型不存在或已下架");
        var ids = selected(userId);
        if (ids.contains(id)) return;
        if (ids.size() >= 3) throw new LimitReached();
        comparisons.add(userId, id);
    }

    public static class LimitReached extends ShoppingException {
        public LimitReached() {
            super(CONFLICT, "最多对比 3 款车型，请先移除一款");
        }
    }

    @Transactional
    public void remove(long userId, long id) {
        if (id <= 0) throw new IllegalArgumentException();
        lockCustomer(userId);
        comparisons.remove(userId, id);
    }

    @Transactional
    public void clear(long userId) {
        lockCustomer(userId);
        comparisons.clear(userId);
    }

    private void lockCustomer(long userId) {
        if (users.lockCustomer(userId) == null) throw new ShoppingException(FORBIDDEN, "账号不可用");
    }

    public List<Long> selected(long userId) {
        return comparisons.selected(userId);
    }

    @Transactional(readOnly = true)
    public Comparison view(long userId) {
        var selection = selected(userId);
        var visible = selection.isEmpty() ? List.<Car>of() : cars.visibleBatch(selection);
        var specs = selection.isEmpty() ? Map.<Long, List<CarSpec>>of() :
            cars.specsBatch(selection).stream().collect(java.util.stream.Collectors.groupingBy(s -> s.carId));
        var cards = new HashMap<Long, CarView>();
        for (var card : catalog.cards(visible)) cards.put(card.id(), card);
        var columns = selection.stream().map(id -> new Comparison.Column(id, cards.get(id))).toList();

        var values = new HashMap<Long, Map<String, String>>();
        for (var car : visible) values.put(car.id, specs(car, specs.getOrDefault(car.id, List.of())));
        var rows = new ArrayList<Comparison.Row>();
        for (String label : List.of("最大功率", "最大扭矩", "0–100 km/h 加速", "最高车速", "驱动形式", "车身类型", "座位数")) {
            var cells = selection.stream().map(id -> values.containsKey(id)
                ? values.get(id).getOrDefault(label, "暂无数据") : "—").toList();
            rows.add(new Comparison.Row(label, cells));
        }
        return new Comparison(columns, rows);
    }

    private Map<String, String> specs(Car car, List<CarSpec> extras) {
        var result = new HashMap<String, String>();
        for (CarSpec spec : extras) {
            String label = switch (spec.specKey) {
                case "POWER_ORIGINAL" -> "最大功率";
                case "SPEED_CONDITION" -> "最高车速";
                case "ACCELERATION_BOUND" -> "0–100 km/h 加速";
                case "BODY_TYPE" -> "车身类型";
                default -> spec.specLabel;
            };
            result.put(label, (spec.specValue + " " + Objects.toString(spec.unit, "")).strip());
        }
        if (car.maxPowerPs != null) result.put("最大功率", car.maxPowerPs + " PS");
        else if (car.maxPowerKw != null) result.put("最大功率", car.maxPowerKw + " kW");
        if (car.maxTorqueNm != null) result.put("最大扭矩", car.maxTorqueNm + " N·m");
        if (car.acceleration0100 != null) result.put("0–100 km/h 加速", car.acceleration0100 + " s");
        if (car.topSpeedKmh != null) result.put("最高车速", car.topSpeedKmh + " km/h");
        if (car.driveType != null) result.put("驱动形式", car.driveType);
        if (car.seats != null) result.put("座位数", car.seats + " 座");
        return result;
    }
}
