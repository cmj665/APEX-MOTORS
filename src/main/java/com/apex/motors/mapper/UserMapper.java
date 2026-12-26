package com.apex.motors.mapper;

import com.apex.motors.entity.User;
import com.apex.motors.vo.Identity;
import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import org.apache.ibatis.annotations.Select;

public interface UserMapper extends BaseMapper<User> {
    @Select("""
        SELECT id, password_hash, role FROM `user`
        WHERE username=#{username} AND status='ENABLED' AND role IN ('CUSTOMER','ADMIN')
        """)
    User credentials(String username);

    @Select("SELECT id, role FROM `user` WHERE id=#{id} AND status='ENABLED'")
    Identity active(long id);

    @Select("SELECT id, role FROM `user` WHERE id=#{id} AND status='ENABLED' AND role='CUSTOMER' FOR UPDATE")
    Identity lockCustomer(long id);

    @Select("SELECT COALESCE(NULLIF(display_name,''), username) FROM `user` WHERE id=#{id}")
    String displayName(long id);
}
