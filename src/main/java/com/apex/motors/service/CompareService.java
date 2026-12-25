package com.apex.motors.service;

import com.apex.motors.entity.Car;
import com.apex.motors.entity.CarSpec;
import com.apex.motors.mapper.CarMapper;
import com.apex.motors.vo.CarView;
import com.apex.motors.vo.Comparison;
import org.springframework.stereotype.Service;
import org.springframework.web.context.annotation.SessionScope;
import java.util.*;
import static org.springframework.http.HttpStatus.*;

@Service
@SessionScope
public class CompareService {
    private final CarMapper cars;
    private final CarService catalog;
    private final Set<Long> ids = new LinkedHashSet<>();

    public CompareService(CarMapper cars, CarService catalog) {
        this.cars = cars;
        this.catalog = catalog;
    }

    public synchronized void add(long id) {
        if (id <= 0) throw new IllegalArgumentException();
        if (cars.visible(id) == null) throw new ShoppingException(NOT_FOUND, "车型不存在或已下架");
        if (ids.contains(id)) return;
        if (ids.size() >= 3) throw new ShoppingException(CONFLICT, "最多对比 3 款车型，请先移除一款");
        ids.add(id);
    }

    public synchronized void remove(long id) {
        if (id <= 0) throw new IllegalArgumentException();
        ids.remove(id);
    }

    public synchronized void clear() {
        ids.clear();
    }

    public synchronized List<Long> selected() {
        return List.copyOf(ids);
    }

    public Comparison view() {
        var selection = selected();
        var visible = selection.stream().map(cars::visible).filter(Objects::nonNull).toList();
        var cards = new HashMap<Long, CarView>();
        for (var card : catalog.cards(visible)) cards.put(card.id(), card);
        var columns = selection.stream().map(id -> new Comparison.Column(id, cards.get(id))).toList();

        var values = new HashMap<Long, Map<String, String>>();
        for (var car : visible) values.put(car.id, specs(car));
        var rows = new ArrayList<Comparison.Row>();
        for (String label : List.of("最大功率", "最大扭矩", "0–100 km/h 加速", "最高车速", "驱动形式", "车身类型", "座位数")) {
            var cells = selection.stream().map(id -> values.containsKey(id)
                ? values.get(id).getOrDefault(label, "暂无数据") : "—").toList();
            rows.add(new Comparison.Row(label, cells));
        }
        return new Comparison(columns, rows);
    }

    private Map<String, String> specs(Car car) {
        var result = new HashMap<String, String>();
        for (CarSpec spec : cars.specs(car.id)) {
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
