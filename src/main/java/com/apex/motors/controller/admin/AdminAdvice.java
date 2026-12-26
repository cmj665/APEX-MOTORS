package com.apex.motors.controller.admin;

import com.apex.motors.service.admin.*;
import com.apex.motors.vo.Identity;
import org.springframework.dao.*;
import org.springframework.http.HttpStatus;
import org.springframework.ui.Model;
import org.springframework.validation.BindException;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.method.annotation.MethodArgumentTypeMismatchException;
import org.springframework.web.multipart.MaxUploadSizeExceededException;
import jakarta.servlet.http.HttpServletResponse;

@ControllerAdvice(basePackageClasses = AdminController.class)
public class AdminAdvice {
    private final AdminOperationsService operations;

    public AdminAdvice(AdminOperationsService operations) {
        this.operations = operations;
    }

    @ModelAttribute
    public void operator(@SessionAttribute Identity identity, Model model) {
        model.addAttribute("operator", operations.user(identity.id()).username());
    }

    @ExceptionHandler(AdminException.class)
    public String business(AdminException error, Model model, HttpServletResponse response) {
        response.setStatus(error.status.value());
        model.addAttribute("error", error.getMessage());
        return "admin/error";
    }

    @ExceptionHandler(BindException.class)
    @ResponseStatus(HttpStatus.BAD_REQUEST)
    public String binding(BindException error, Model model) {
        var field = error.getFieldError();
        model.addAttribute("error", field == null ? "表单数据无效" : "请检查字段 " + field.getField() + " 的输入格式");
        return "admin/error";
    }

    @ExceptionHandler({IllegalArgumentException.class, MethodArgumentTypeMismatchException.class,
        org.springframework.web.bind.MissingServletRequestParameterException.class})
    @ResponseStatus(HttpStatus.BAD_REQUEST)
    public String invalid(Model model) {
        model.addAttribute("error", "参数无效，请检查必填项、数字和日期范围");
        return "admin/error";
    }

    @ExceptionHandler(DuplicateKeyException.class)
    @ResponseStatus(HttpStatus.CONFLICT)
    public String duplicate(Model model) {
        model.addAttribute("error", "编码、同级分类名称或规格键已存在");
        return "admin/error";
    }

    @ExceptionHandler(MaxUploadSizeExceededException.class)
    @ResponseStatus(HttpStatus.PAYLOAD_TOO_LARGE)
    public String size(Model model) {
        model.addAttribute("error", "图片不能超过 5 MB");
        return "admin/error";
    }
}
