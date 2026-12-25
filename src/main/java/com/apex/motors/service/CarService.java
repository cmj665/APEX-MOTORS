package com.apex.motors.service;

import com.apex.motors.dto.CarQuery;
import com.apex.motors.vo.CarView;
import java.util.Optional;

public interface CarService {
    CarView.Catalog catalog(CarQuery query);
    Optional<CarView.Detail> detail(long id);
}
