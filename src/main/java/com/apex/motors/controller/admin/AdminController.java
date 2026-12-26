package com.apex.motors.controller.admin;

import com.apex.motors.dto.admin.AdminQuery;
import com.apex.motors.dto.admin.CatalogForms.Adjustment;
import com.apex.motors.service.admin.*;
import com.apex.motors.vo.Identity;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

@Controller
@RequestMapping("/admin")
public class AdminController {
    private final AdminOperationsService operations;
    private final AdminCatalogService catalog;

    public AdminController(AdminOperationsService operations, AdminCatalogService catalog) {
        this.operations = operations;
        this.catalog = catalog;
    }

    @GetMapping
    public String dashboard(Model model) {
        model.addAttribute("dashboard", operations.dashboard());
        return "admin/dashboard";
    }

    @GetMapping("/users")
    public String users(@ModelAttribute("filter") AdminQuery query, Model model) {
        model.addAttribute("page", operations.users(query));
        return "admin/users";
    }

    @GetMapping("/users/{id}")
    public String user(@PathVariable long id, Model model) {
        model.addAttribute("user", operations.user(id));
        return "admin/user";
    }

    @PostMapping("/users/{id}/status")
    public String status(@PathVariable long id, @RequestParam String status, RedirectAttributes redirect) {
        operations.changeUser(id, status);
        redirect.addFlashAttribute("message", "账号状态已更新");
        return "redirect:/admin/users/" + id;
    }

    @GetMapping("/orders")
    public String orders(@ModelAttribute("filter") AdminQuery query, Model model) {
        model.addAttribute("page", operations.orders(query));
        return "admin/orders";
    }

    @GetMapping("/orders/{number}")
    public String order(@PathVariable String number, Model model) {
        model.addAttribute("orderView", operations.order(number));
        return "admin/order";
    }

    @PostMapping("/orders/{number}/deliver")
    public String deliver(@PathVariable String number, @RequestParam String target, RedirectAttributes redirect) {
        operations.deliver(number, target);
        redirect.addFlashAttribute("message", "订单状态已更新");
        return "redirect:/admin/orders/" + number;
    }

    @GetMapping("/appointments")
    public String bookings(@ModelAttribute("filter") AdminQuery query, Model model) {
        model.addAttribute("page", operations.bookings(query));
        return "admin/appointments";
    }

    @GetMapping("/appointments/{number}")
    public String booking(@PathVariable String number, Model model) {
        model.addAttribute("booking", operations.booking(number));
        return "admin/appointment";
    }

    @PostMapping("/appointments/{number}/review")
    public String review(@PathVariable String number, @RequestParam String target, @RequestParam String remark,
                         RedirectAttributes redirect) {
        operations.review(number, target, remark);
        redirect.addFlashAttribute("message", "预约已处理");
        return "redirect:/admin/appointments/" + number;
    }

    @GetMapping("/inventory")
    public String inventory(@ModelAttribute("filter") AdminQuery query, Model model) {
        model.addAttribute("page", catalog.cars(query));
        return "admin/inventory";
    }

    @GetMapping("/inventory/logs")
    public String ledger(@ModelAttribute("filter") AdminQuery query, Model model) {
        model.addAttribute("page", operations.ledger(query));
        return "admin/ledger";
    }

    @PostMapping("/inventory/{id}")
    public String adjust(@SessionAttribute Identity identity, @PathVariable long id,
                         @ModelAttribute Adjustment form, RedirectAttributes redirect) {
        operations.adjust(identity.id(), id, form);
        redirect.addFlashAttribute("message", "库存已调整");
        return "redirect:/admin/inventory/logs?carId=" + id;
    }
}
