package com.apex.motors.entity;

import java.math.BigDecimal;
public class Car {
    public Long id;
    public String name;
    public String coverImage;
    public BigDecimal price;
    public Long brandId;
    public Long categoryId;
    public String summary;
    public String description;
    public String priceNote;
    public String powerType;
    public Integer maxPowerPs;
    public Integer maxPowerKw;
    public Integer maxTorqueNm;
    @com.baomidou.mybatisplus.annotation.TableField("acceleration_0_100")
    public BigDecimal acceleration0100;
    public Integer topSpeedKmh;
    public String driveType;
    public Integer seats;
    public Integer stock;
}
