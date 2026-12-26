package com.apex.motors.config;

import com.apex.motors.service.impl.LoginService;
import com.apex.motors.vo.Identity;
import jakarta.servlet.http.*;
import org.springframework.stereotype.Component;
import org.springframework.web.method.HandlerMethod;
import org.springframework.web.servlet.HandlerInterceptor;
import org.springframework.web.servlet.HandlerMapping;
import java.util.Set;
import java.util.UUID;

@Component
public class AccountInterceptor implements HandlerInterceptor {
    private final LoginService login;

    public AccountInterceptor(LoginService login) {
        this.login = login;
    }

    @Override
    public boolean preHandle(HttpServletRequest request, HttpServletResponse response, Object handler)
            throws Exception {
        String path = request.getServletPath();
        if (path.isEmpty()) path = request.getRequestURI().substring(request.getContextPath().length());
        if (path.equals("/error")) return true;
        if (handler instanceof HandlerMethod) {
            path = request.getAttribute(HandlerMapping.BEST_MATCHING_PATTERN_ATTRIBUTE).toString();
        } else if (!path.startsWith("/admin") && !path.startsWith("/garage") && !path.startsWith("/account/")
                && !path.startsWith("/cart") && !path.startsWith("/compare")) {
            return true;
        }

        boolean admin = path.equals("/admin") || path.startsWith("/admin/");
        boolean restricted = admin || path.equals("/garage") || path.startsWith("/garage/")
            || path.startsWith("/account/") || path.startsWith("/checkout")
            || path.startsWith("/payment/") || path.equals("/test-drive") || path.startsWith("/test-drive/")
            || path.equals("/compare") || path.startsWith("/compare/")
            || path.equals("/cart") || path.startsWith("/cart/");
        var session = request.getSession(false);
        if (session == null && !restricted && !path.equals("/login") && !path.equals("/register")
                && request.getMethod().equals("GET")) {
            return true;
        }
        session = request.getSession();
        var identity = (Identity) session.getAttribute("identity");
        if (identity != null && !login.active(identity)) {
            session.invalidate();
            session = request.getSession();
            identity = null;
        }
        response.setHeader("Cache-Control", "no-store");
        if (session.getAttribute("csrf") == null) {
            session.setAttribute("csrf", UUID.randomUUID().toString());
        }

        if (restricted && !path.equals("/admin/login")) {
            if (identity == null) {
                String loginPath = admin ? "/admin/login" : "/login";
                String carId = request.getParameter("carId");
                if (path.equals("/test-drive") && request.getMethod().equals("GET")) {
                    loginPath += carId != null && carId.matches("[1-9][0-9]{0,18}")
                        ? "?carId=" + carId + "&drive=true" : "?drive=true";
                }
                response.sendRedirect(request.getContextPath() + loginPath);
                return false;
            }
            if (identity.admin() != admin) {
                response.sendError(403);
                return false;
            }
        }
        if (!Set.of("GET", "HEAD", "OPTIONS").contains(request.getMethod())
                && !session.getAttribute("csrf").equals(request.getParameter("csrf"))) {
            response.sendError(403);
            return false;
        }
        return true;
    }
}
