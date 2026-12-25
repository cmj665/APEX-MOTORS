package com.apex.motors.controller;

import com.apex.motors.service.CompareService;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.*;

@Controller
@RequestMapping("/compare")
public class CompareController {
    private final CompareService compare;

    public CompareController(CompareService compare) {
        this.compare = compare;
    }

    @GetMapping
    public String page(Model model) {
        model.addAttribute("comparison", compare.view());
        return "compare";
    }

    @PostMapping("/add/{id}")
    public String add(@PathVariable long id) {
        compare.add(id);
        return "redirect:/compare";
    }

    @PostMapping("/{id}/remove")
    public String remove(@PathVariable long id) {
        compare.remove(id);
        return "redirect:/compare";
    }

    @PostMapping("/clear")
    public String clear() {
        compare.clear();
        return "redirect:/compare";
    }
}
