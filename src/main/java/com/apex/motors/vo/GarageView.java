package com.apex.motors.vo;

import java.util.List;

public record GarageView(String displayName, List<CarView> cars, com.baomidou.mybatisplus.extension.plugins.pagination.Page<?> pagination) {}
