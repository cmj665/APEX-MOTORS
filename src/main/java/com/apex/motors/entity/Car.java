package com.apex.motors.entity;

import java.math.BigDecimal;
public class Car {
    public Long id;
    public String sku;
    public String status;
    public Integer version;
    public Integer sortOrder;
    public Boolean recommended;
    public String name;
    public String coverImage;
    public BigDecimal price;
    public Long brandId;
    public Long categoryId;
    public String summary;
    public String description;
    public String priceNote;
    public String powerType;
    @com.baomidou.mybatisplus.annotation.TableField(exist = false)
    public String originalPower;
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
