package com.apex.motors.controller;

import com.apex.motors.service.impl.LoginService;
import jakarta.servlet.http.HttpServletRequest;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.*;

@Controller
public class LoginController {
    private final LoginService service;
    public LoginController(LoginService service) { this.service = service; }
    @GetMapping("/login") public String form() { return "login"; }
    @PostMapping("/login")
    public String login(@RequestParam String username, @RequestParam String password, HttpServletRequest req, Model model) {
        var user = service.authenticate(username,password);
        if (user.isEmpty()) { model.addAttribute("error","用户名或密码无效"); return "login"; }
        req.changeSessionId();
        req.getSession().setAttribute("userId", user.get());
        return "redirect:/";
    }
    @PostMapping("/logout")
    public String logout(HttpServletRequest req) { req.getSession().invalidate(); return "redirect:/"; }
}
