package com.example.demo.config;

import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.security.crypto.password.PasswordEncoder;

/**
 * 密码加密器
 * <p>
 * 只依赖 spring-security-crypto，不引入 starter-security，
 * 因此不会产生 Spring Security 的默认登录页与过滤器链。
 * BCrypt 自带随机盐，同一密码每次加密结果都不同。
 */
@Configuration
public class PasswordConfig {

    @Bean
    public PasswordEncoder passwordEncoder() {
        return new BCryptPasswordEncoder();
    }
}
