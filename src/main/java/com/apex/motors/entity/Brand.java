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
    public String name;
    public String nameEn;
    public String officialUrl;
    public String logoPath;
    public String description;
    public Integer sortOrder;
    public String status;
    public LocalDateTime createdAt;
    public LocalDateTime updatedAt;
}
