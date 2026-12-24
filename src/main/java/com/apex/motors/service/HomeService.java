package com.apex.motors.service;

import com.apex.motors.dto.HomeQuery;
import com.apex.motors.vo.HomeView;
public interface HomeService { HomeView load(HomeQuery query); }
