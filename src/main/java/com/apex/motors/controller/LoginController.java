package com.apex.motors.controller;

import com.apex.motors.dto.LoginForm;
import com.apex.motors.service.CompareService;
import com.apex.motors.service.impl.LoginService;
import jakarta.servlet.http.HttpServletRequest;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;
import java.util.UUID;

@Controller
public class LoginController {
    private final LoginService service;
    private final CompareService compare;

    public LoginController(LoginService service, CompareService compare) {
        this.service = service;
        this.compare = compare;
    }

    @GetMapping({"/login", "/admin/login"})
    public String form(HttpServletRequest request, Model model, @RequestParam(required=false) Long carId,
                       @RequestParam(defaultValue="false") boolean drive) {
        model.addAttribute("drive", drive);
        model.addAttribute("register", false);
        model.addAttribute("admin", "/admin/login".equals(request.getAttribute(org.springframework.web.servlet.HandlerMapping.BEST_MATCHING_PATTERN_ATTRIBUTE)));
        model.addAttribute("carId", carId);
        return "login";
    }

    @PostMapping({"/login", "/admin/login"})
    public String login(@RequestParam String username, @RequestParam String password,
                        @RequestParam(required=false) Long carId, @RequestParam(defaultValue="false") boolean drive,
                        HttpServletRequest request, Model model) {
        form(request, model, carId, drive);
        boolean admin = (boolean) model.getAttribute("admin");
        var identity = service.authenticate(new LoginForm(username, password), admin);
        if (identity.isEmpty()) {
            model.addAttribute("error", "用户名或密码无效");
            model.addAttribute("username", username);
            return "login";
        }
        request.changeSessionId();
        var session = request.getSession();
        session.removeAttribute("confirmation");
        if (session.getAttribute("identity") != null) compare.clear();
        session.setAttribute("identity", identity.get());
        session.setAttribute("csrf", UUID.randomUUID().toString());
        if (admin) return "redirect:/admin";
        if (drive && carId != null && carId > 0) return "redirect:/test-drive?carId=" + carId;
        return carId != null && carId > 0 ? "redirect:/cars/" + carId : "redirect:/garage";
    }

    @GetMapping("/register")
    public String registration(Model model, @RequestParam(required=false) Long carId,
                               @RequestParam(defaultValue="false") boolean drive) {
        model.addAttribute("drive", drive);
        model.addAttribute("admin", false);
        model.addAttribute("register", true);
        model.addAttribute("carId", carId);
        return "login";
    }

    @PostMapping("/register")
    public String register(@RequestParam String username, @RequestParam String password,
                           @RequestParam String confirmation, @RequestParam(required=false) Long carId,
                           @RequestParam(defaultValue="false") boolean drive, Model model, RedirectAttributes redirect) {
        String name = username.strip();
        String error = service.register(new LoginForm(name, password), confirmation);
        if (error != null) {
            model.addAttribute("error", error);
            model.addAttribute("username", name);
            return registration(model, carId, drive);
        }
        redirect.addFlashAttribute("username", name);
        redirect.addFlashAttribute("message", "注册成功，请登录");
        if (carId != null && carId > 0) redirect.addAttribute("carId", carId);
        if (drive) redirect.addAttribute("drive", true);
        return "redirect:/login";
    }

    @GetMapping("/admin")
    public String admin() {
        return "admin";
    }

    @PostMapping("/logout")
    public String logout(HttpServletRequest request) {
        request.getSession().invalidate();
        return "redirect:/";
    }
}
