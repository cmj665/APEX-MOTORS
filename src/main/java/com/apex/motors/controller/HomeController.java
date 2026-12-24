package com.apex.motors.controller;

import com.apex.motors.dto.HomeQuery;
import com.apex.motors.service.HomeService;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.*;

@Controller
public class HomeController {
    private final HomeService service;
    public HomeController(HomeService service) { this.service = service; }
    @GetMapping("/")
    public String home(@RequestParam(defaultValue="1") int page, Model model) {
        model.addAttribute("home", service.load(new HomeQuery(page)));
        return "home";
    }
}
