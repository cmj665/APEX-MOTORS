package com.apex.motors.controller;

import com.apex.motors.service.GarageService;
import com.apex.motors.vo.Identity;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.server.ResponseStatusException;
import static org.springframework.http.HttpStatus.NOT_FOUND;

@Controller
@RequestMapping("/garage")
public class GarageController {
    private final GarageService garage;

    public GarageController(GarageService garage) {
        this.garage = garage;
    }

    @GetMapping
    public String page(@RequestParam(defaultValue="1") int page, @SessionAttribute Identity identity, Model model) {
        var view = garage.garage(page, identity.id());
        model.addAttribute("garage", view);
        model.addAttribute("pagination", view.pagination());
        return "garage";
    }

    @PostMapping("/favorites/{id}")
    public String add(@SessionAttribute Identity identity, @PathVariable long id) {
        if (id <= 0) throw new IllegalArgumentException();
        if (!garage.add(identity.id(), id)) throw new ResponseStatusException(NOT_FOUND);
        return "redirect:/cars/" + id;
    }

    @PostMapping("/favorites/{id}/remove")
    public String remove(@SessionAttribute Identity identity, @PathVariable long id,
                         @RequestParam(defaultValue="false") boolean detail) {
        if (id <= 0) throw new IllegalArgumentException();
        garage.remove(identity.id(), id);
        return detail ? "redirect:/cars/" + id : "redirect:/garage";
    }
}
