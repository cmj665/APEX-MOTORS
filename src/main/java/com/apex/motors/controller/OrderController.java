package com.apex.motors.controller;

import com.apex.motors.dto.CheckoutForm;
import com.apex.motors.entity.SalesOrder;
import com.apex.motors.service.OrderService;
import com.apex.motors.vo.*;
import jakarta.servlet.http.HttpSession;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

@Controller
public class OrderController {
    private final OrderService orders;

    public OrderController(OrderService orders) {
        this.orders = orders;
    }

    @GetMapping("/checkout")
    public String checkout(@SessionAttribute Identity identity, HttpSession session, Model model,
                           @RequestParam(required = false) java.util.List<Long> itemIds,
                           @RequestParam(defaultValue = "false") boolean selection) {
        var confirmation = orders.checkout(identity.id(),
            selection && itemIds == null ? java.util.List.of() : itemIds);
        session.setAttribute("confirmation", confirmation);
        model.addAttribute("checkout", confirmation);
        return "checkout";
    }

    @PostMapping("/checkout")
    public String create(@SessionAttribute Identity identity, @SessionAttribute(required=false) Checkout confirmation,
                         @ModelAttribute CheckoutForm form, HttpSession session) {
        String number = orders.create(identity.id(), confirmation, form);
        session.removeAttribute("confirmation");
        return "redirect:/account/orders/" + number;
    }

    @GetMapping("/account/orders")
    public String history(@RequestParam(defaultValue="1") int page, @SessionAttribute Identity identity, @RequestParam(required=false) SalesOrder.Status status,
                          Model model) {
        var results = orders.history(page, identity.id(), status);
        model.addAttribute("pagination", results);
        model.addAttribute("orders", results.getRecords());
        model.addAttribute("filters", SalesOrder.Status.values());
        model.addAttribute("filter", status);
        return "orders";
    }

    @GetMapping("/account/orders/{number}")
    public String detail(@SessionAttribute Identity identity, @PathVariable String number, Model model) {
        model.addAttribute("detail", orders.detail(identity.id(), number));
        return "order";
    }

    @GetMapping("/payment/{number}")
    public String payment(@SessionAttribute Identity identity, @PathVariable String number, Model model) {
        model.addAttribute("order", orders.pending(identity.id(), number));
        return "payment";
    }

    @PostMapping("/payment/{number}/success")
    public String success(@SessionAttribute Identity identity, @PathVariable String number, RedirectAttributes redirect) {
        orders.pay(identity.id(), number, true);
        redirect.addFlashAttribute("message", "模拟全款支付成功");
        return "redirect:/account/orders/" + number;
    }

    @PostMapping("/payment/{number}/failure")
    public String failure(@SessionAttribute Identity identity, @PathVariable String number, RedirectAttributes redirect) {
        orders.pay(identity.id(), number, false);
        redirect.addFlashAttribute("message", "模拟支付失败，订单仍待支付");
        return "redirect:/account/orders/" + number;
    }

    @GetMapping("/account/orders/{number}/cancel")
    public String confirmCancel(@SessionAttribute Identity identity, @PathVariable String number, Model model) {
        model.addAttribute("order", orders.pending(identity.id(), number));
        return "cancel-order";
    }

    @PostMapping("/account/orders/{number}/cancel")
    public String cancel(@SessionAttribute Identity identity, @PathVariable String number, RedirectAttributes redirect) {
        orders.cancel(identity.id(), number);
        redirect.addFlashAttribute("message", "订单已取消，库存已恢复");
        return "redirect:/account/orders/" + number;
    }
}
