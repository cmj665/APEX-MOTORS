package com.apex.motors.service;

import com.apex.motors.dto.CarQuery;
import com.apex.motors.vo.CarView;
import java.util.Optional;
import java.util.List;
import com.apex.motors.entity.Car;

public interface CarService {
    CarView.Catalog catalog(CarQuery query);
    List<CarView> cards(List<Car> cars);
    Optional<CarView.Detail> detail(long id);
}
