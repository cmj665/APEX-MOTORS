package com.apex.motors.entity;

import com.baomidou.mybatisplus.annotation.TableName;

@TableName("`user`")
public class User {
    public Long id;
    public String username;
    public String passwordHash;
    public String displayName;
    public String role;
    public String status;
}
