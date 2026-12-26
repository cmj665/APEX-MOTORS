package com.apex.motors.controller;

import com.apex.motors.service.CompareService;
import com.apex.motors.vo.Identity;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

@Controller
@RequestMapping("/compare")
public class CompareController {
    private final CompareService compare;

    public CompareController(CompareService compare) {
        this.compare = compare;
    }

    @GetMapping
    public String page(@SessionAttribute Identity identity, Model model) {
        model.addAttribute("comparison", compare.view(identity.id()));
        return "compare";
    }

    @PostMapping("/add/{id}")
    public String add(@SessionAttribute Identity identity, @PathVariable long id) {
        compare.add(identity.id(), id);
        return "redirect:/compare";
    }

    @ExceptionHandler(CompareService.LimitReached.class)
    public String limit(CompareService.LimitReached error, RedirectAttributes redirect) {
        redirect.addFlashAttribute("compareNotice", error.getMessage());
        return "redirect:/compare";
    }

    @PostMapping("/{id}/remove")
    public String remove(@SessionAttribute Identity identity, @PathVariable long id) {
        compare.remove(identity.id(), id);
        return "redirect:/compare";
    }

    @PostMapping("/clear")
    public String clear(@SessionAttribute Identity identity) {
        compare.clear(identity.id());
        return "redirect:/compare";
    }
}
