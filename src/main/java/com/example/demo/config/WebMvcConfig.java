package com.example.demo.config;

import com.example.demo.interceptor.LoginInterceptor;
import org.springframework.context.annotation.Configuration;
import org.springframework.web.servlet.config.annotation.InterceptorRegistry;
import org.springframework.web.servlet.config.annotation.WebMvcConfigurer;

/**
 * 拦截器注册配置
 * <p>
 * 拦截：实时大屏（内部含双城对比 / 历史回放 Tab）、AQI 数据接口
 * 放行：登录页、登录/注册/退出接口、静态资源
 */
@Configuration
public class WebMvcConfig implements WebMvcConfigurer {

    private final LoginInterceptor loginInterceptor;

    public WebMvcConfig(LoginInterceptor loginInterceptor) {
        this.loginInterceptor = loginInterceptor;
    }

    @Override
    public void addInterceptors(InterceptorRegistry registry) {
        registry.addInterceptor(loginInterceptor)
                .addPathPatterns(
                        "/dashboard.html",
                        "/api/aqi/**"
                )
                .excludePathPatterns(
                        // 页面
                        "/", "/index.html", "/register.html",
                        // 登录 / 注册 / 退出接口
                        "/api/login", "/api/register", "/api/logout",
                        // 静态资源（保证登录页能正常加载样式与脚本）
                        "/css/**", "/js/**", "/images/**", "/img/**",
                        "/fonts/**", "/favicon.ico", "/webjars/**",
                        // 错误页
                        "/error"
                );
    }
}
