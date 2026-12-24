package com.apex.motors.config;

import com.baomidou.mybatisplus.annotation.DbType;
import com.baomidou.mybatisplus.extension.plugins.MybatisPlusInterceptor;
import com.baomidou.mybatisplus.extension.plugins.inner.PaginationInnerInterceptor;
import jakarta.servlet.http.*;
import org.springframework.context.annotation.*;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.web.servlet.*;
import org.springframework.web.servlet.config.annotation.*;
import java.util.UUID;

@Configuration
public class WebConfig implements WebMvcConfigurer {
    private final JdbcTemplate jdbc;
    public WebConfig(JdbcTemplate jdbc) { this.jdbc = jdbc; }
    @Bean
    MybatisPlusInterceptor pagination() {
        var plugin = new MybatisPlusInterceptor();
        plugin.addInnerInterceptor(new PaginationInnerInterceptor(DbType.MYSQL));
        return plugin;
    }
    public void addResourceHandlers(ResourceHandlerRegistry registry) {
        registry.addResourceHandler("/src/main/resources/static/images/**").addResourceLocations("classpath:/static/images/");
    }
    public void addInterceptors(InterceptorRegistry registry) {
        registry.addInterceptor(new HandlerInterceptor() {
            public boolean preHandle(HttpServletRequest req, HttpServletResponse res, Object handler) throws Exception {
                var session = req.getSession();
                if (session.getAttribute("csrf") == null) session.setAttribute("csrf", UUID.randomUUID().toString());
                if (!"POST".equals(req.getMethod()) || session.getAttribute("csrf").equals(req.getParameter("csrf"))) return true;
                res.sendError(403);
                return false;
            }
        }).addPathPatterns("/login","/logout","/admin/**","/account/**","/checkout","/payment/**","/test-drive/**","/compare/**");
        registry.addInterceptor(new HandlerInterceptor() {
            public boolean preHandle(HttpServletRequest req, HttpServletResponse res, Object handler) throws Exception {
                var session = req.getSession(false);
                Object id = session == null ? null : session.getAttribute("userId");
                if (id == null) { res.sendRedirect(req.getContextPath()+"/login"); return false; }
                String required = req.getServletPath().startsWith("/admin") ? "ADMIN" : "CUSTOMER";
                if (jdbc.queryForObject("select count(*) from `user` where id=? and role=? and status='ENABLED'",
                        Integer.class, id, required) == 1) return true;
                res.sendError(403);
                return false;
            }
        }).addPathPatterns("/admin","/admin/**","/account/**","/checkout","/payment/**","/test-drive/**");
    }
}
