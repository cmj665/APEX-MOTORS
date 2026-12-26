package com.apex.motors.controller;

import com.apex.motors.dto.AppointmentForm;
import com.apex.motors.service.AppointmentException;
import com.apex.motors.service.AppointmentService;
import com.apex.motors.vo.Identity;
import jakarta.servlet.http.HttpServletResponse;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

@Controller
public class AppointmentController {
    private final AppointmentService appointments;

    public AppointmentController(AppointmentService appointments) {
        this.appointments = appointments;
    }

    @GetMapping(value="/test-drive", params="!carId")
    public String choose(@SessionAttribute Identity identity, Model model) {
        model.addAttribute("options", appointments.driveOptions(identity));
        return "drive-choice";
    }

    @GetMapping(value="/test-drive", params="carId")
    public String form(@SessionAttribute Identity identity, @RequestParam long carId, Model model) {
        model.addAttribute("car", appointments.vehicle(identity, carId));
        model.addAttribute("earliest", appointments.earliest());
        return "test-drive";
    }

    @PostMapping("/test-drive")
    public String create(@SessionAttribute Identity identity, @RequestParam long carId,
                         @ModelAttribute("form") AppointmentForm form, Model model,
                         HttpServletResponse response, RedirectAttributes redirect) {
        try {
            appointments.create(identity, carId, form);
        } catch (AppointmentException error) {
            if (error.status().value() != 400 && error.status().value() != 409) throw error;
            response.setStatus(error.status().value());
            model.addAttribute("error", error.getMessage());
            return form(identity, carId, model);
        }
        redirect.addFlashAttribute("message", "预约已提交，等待审核");
        return "redirect:/account/appointments";
    }

    @GetMapping("/account/appointments")
    public String history(@RequestParam(defaultValue="1") int page, @SessionAttribute Identity identity, Model model) {
        var results = appointments.history(page, identity);
        model.addAttribute("pagination", results);
        model.addAttribute("appointments", results.getRecords());
        return "appointments";
    }

    @PostMapping("/account/appointments/{number}/cancel")
    public String cancel(@SessionAttribute Identity identity, @PathVariable String number,
                         RedirectAttributes redirect) {
        appointments.cancel(identity, number);
        redirect.addFlashAttribute("message", "预约已取消");
        return "redirect:/account/appointments";
    }

    @ExceptionHandler(AppointmentException.class)
    public String error(AppointmentException error, HttpServletResponse response, Model model) {
        response.setStatus(error.status().value());
        model.addAttribute("appointmentError", true);
        model.addAttribute("message", error.getMessage());
        return "problem";
    }
}
