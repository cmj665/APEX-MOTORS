package com.apex.motors.controller;

import com.apex.motors.service.CartService;
import com.apex.motors.vo.Identity;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.*;

@Controller
@RequestMapping("/cart")
public class CartController {
    private final CartService cart;

    public CartController(CartService cart) {
        this.cart = cart;
    }

    @GetMapping
    public String page(@SessionAttribute Identity identity, Model model) {
        var view = cart.view(identity.id());
        model.addAttribute("cart", view);
        model.addAttribute("eligible", view.eligible());
        return "cart";
    }

    @PostMapping("/add/{carId}")
    public String add(@SessionAttribute Identity identity, @PathVariable long carId) {
        cart.add(identity.id(), carId);
        return "redirect:/cart";
    }

    @PostMapping("/{id}/quantity")
    public String change(@SessionAttribute Identity identity, @PathVariable long id,
                         @RequestParam int version, @RequestParam int quantity) {
        cart.change(identity.id(), id, version, quantity);
        return "redirect:/cart";
    }

    @PostMapping("/{id}/remove")
    public String remove(@SessionAttribute Identity identity, @PathVariable long id, @RequestParam int version) {
        cart.remove(identity.id(), id, version);
        return "redirect:/cart";
    }
}
