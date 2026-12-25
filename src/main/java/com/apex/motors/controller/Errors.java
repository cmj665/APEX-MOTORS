package com.apex.motors.controller;

import org.springframework.web.bind.annotation.*;
import com.apex.motors.service.ShoppingException;
import jakarta.servlet.http.HttpServletResponse;
import org.springframework.web.method.annotation.MethodArgumentTypeMismatchException;
import org.springframework.http.HttpStatus;
import org.springframework.ui.Model;
import org.springframework.dao.DataAccessException;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import java.sql.SQLException;

@ControllerAdvice
public class Errors {
    private static final Logger log = LoggerFactory.getLogger(Errors.class);

    @ExceptionHandler(ShoppingException.class)
    String shopping(ShoppingException error, Model model, HttpServletResponse response) {
        response.setStatus(error.status().value());
        model.addAttribute("message", error.getMessage());
        model.addAttribute("shopping", true);
        return "problem";
    }

    @ExceptionHandler({IllegalArgumentException.class, MethodArgumentTypeMismatchException.class})
    @ResponseStatus(HttpStatus.BAD_REQUEST)
    String invalid(Model model) { model.addAttribute("message","请求参数无效"); return "problem"; }
    @ExceptionHandler(DataAccessException.class)
    @ResponseStatus(HttpStatus.SERVICE_UNAVAILABLE)
    String unavailable(DataAccessException error, Model model) {
        // Keep connection details on the server, away from the public error page.
        Throwable cause = error.getMostSpecificCause();
        if (cause instanceof SQLException sql) {
            log.error("数据库访问失败 SQLState={} code={} reason={}",
                    sql.getSQLState(), sql.getErrorCode(), sql.getMessage());
        } else {
            log.error("数据库访问失败 {}: {}", cause.getClass().getSimpleName(), cause.getMessage());
        }
        model.addAttribute("message", "数据库暂不可用");
        return "problem";
    }
}
