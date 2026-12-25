package com.apex.motors.controller;

import com.apex.motors.service.BrandService;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;

@Controller
public class
BrandController {
    private final BrandService brandService;

    public BrandController(BrandService brandService) { this.brandService = brandService; }

    @GetMapping("/brands")
    public String list(Model model) {
        model.addAttribute("brands", brandService.listAll());
        return "brand/list";
    }
}
