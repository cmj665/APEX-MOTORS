package com.apex.motors.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import java.time.LocalDateTime;

@TableName("brand")
public class Brand {
    @TableId(type = IdType.AUTO)
    public Long id;
    public String code;
    public String country;
    public String name;
    @com.baomidou.mybatisplus.annotation.TableField(updateStrategy = com.baomidou.mybatisplus.annotation.FieldStrategy.ALWAYS)
    public String nameEn;
    public String officialUrl;
    public String logoPath;
    @com.baomidou.mybatisplus.annotation.TableField(updateStrategy = com.baomidou.mybatisplus.annotation.FieldStrategy.ALWAYS)
    public String description;
    public Integer sortOrder;
    public String status;
    public LocalDateTime createdAt;
    public LocalDateTime updatedAt;
}
