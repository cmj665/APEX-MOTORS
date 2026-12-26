package com.apex.motors.controller;

import com.apex.motors.dto.CarQuery;
import com.apex.motors.service.CarService;
import com.apex.motors.service.GarageService;
import com.apex.motors.service.CompareService;
import com.apex.motors.vo.Identity;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.*;
import jakarta.servlet.http.HttpServletResponse;

@Controller
@RequestMapping("/cars")
public class CarController {
    private final CarService service;

    private final GarageService garage;
    private final CompareService compare;

    public CarController(CarService service, GarageService garage, CompareService compare) {
        this.compare = compare;
        this.garage = garage;
        this.service = service;
    }

    @ModelAttribute("selected")
    public java.util.List<Long> selected(@SessionAttribute(required=false) Identity identity) {
        return identity == null || identity.admin() ? java.util.List.of() : compare.selected(identity.id());
    }

    @GetMapping
    public String list(@ModelAttribute("query") CarQuery query, Model model) {
        model.addAttribute("catalog", service.catalog(query));
        return "car/list";
    }

    @GetMapping("/{id}")
    public String detail(@PathVariable long id, @SessionAttribute(required=false) Identity identity, Model model, HttpServletResponse response) {
        var detail = service.detail(id);
        if (detail.isEmpty()) {
            response.setStatus(404);
            model.addAttribute("message", "车型不存在或已下架");
            return "problem";
        }
        model.addAttribute("detail", detail.get());
        model.addAttribute("saved", identity != null && !identity.admin() && garage.contains(identity.id(), id));
        return "car/detail";
    }
}
