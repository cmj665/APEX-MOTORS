package com.apex.motors.service.impl;

import com.apex.motors.entity.Brand;
import com.apex.motors.mapper.BrandMapper;
import com.apex.motors.service.BrandService;
import com.baomidou.mybatisplus.core.conditions.query.QueryWrapper;
import org.springframework.stereotype.Service;
import java.util.List;

@Service
public class BrandServiceImpl implements BrandService {
    private final BrandMapper brandMapper;

    public BrandServiceImpl(BrandMapper brandMapper) { this.brandMapper = brandMapper; }

    @Override
    public List<Brand> listAll() {
        return brandMapper.selectList(new QueryWrapper<Brand>().eq("status", "ENABLED").orderByAsc("sort_order", "id"));
    }
}
