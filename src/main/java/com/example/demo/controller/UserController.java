package com.example.demo.controller;

import com.example.demo.entity.User;
import com.example.demo.interceptor.LoginInterceptor;
import com.example.demo.mapper.UserMapper;
import org.springframework.dao.DuplicateKeyException;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import javax.servlet.http.HttpSession;
import java.util.Collections;
import java.util.Map;

/**
 * 用户注册接口
 * <p>
 * 响应体统一为 {"message": "..."}，与前端 register.html 的解析逻辑对应。
 * 失败时使用 4xx 状态码，不要用 200 —— 前端以 response.ok 判断成功，
 * 若"用户名已存在"也返回 200，页面会误判为注册成功并跳转到大屏。
 */
@RestController
@RequestMapping("/api")
public class UserController {

    private final UserMapper userMapper;
    private final PasswordEncoder passwordEncoder;

    public UserController(UserMapper userMapper, PasswordEncoder passwordEncoder) {
        this.userMapper = userMapper;
        this.passwordEncoder = passwordEncoder;
    }

    /**
     * 用户注册
     * POST /api/register
     * 请求体：{"username":"zhangsan","password":"123456"}
     *
     * @param user 前端 JSON 自动反序列化而来
     * @return {"message":"注册成功"} 或失败原因
     */
    @PostMapping("/register")
    public ResponseEntity<Map<String, String>> register(@RequestBody User user, HttpSession session) {

        String username = user.getUsername() == null ? "" : user.getUsername().trim();
        String password = user.getPassword() == null ? "" : user.getPassword();

        // 1. 基础校验（前端也校验了，但后端必须自己再校验一次）
        if (username.isEmpty() || password.isEmpty()) {
            return ResponseEntity.badRequest().body(message("用户名和密码不能为空"));
        }

        // 2. 用户名是否已存在
        if (userMapper.selectByUsername(username) != null) {
            return ResponseEntity.status(HttpStatus.CONFLICT).body(message("用户名已存在"));
        }

        // 3. 插入。username 上有唯一索引，并发场景下可能仍触发重复，
        //    捕获后同样按"用户名已存在"返回，避免直接把 SQL 异常抛给前端
        user.setUsername(username);
        // BCrypt 加密后入库，明文密码不落库；同一密码每次哈希结果都不同（随机盐）
        user.setPassword(passwordEncoder.encode(password));
        try {
            userMapper.insert(user);
        } catch (DuplicateKeyException e) {
            return ResponseEntity.status(HttpStatus.CONFLICT).body(message("用户名已存在"));
        }

        // 4. 注册即登录：写入 session，避免前端跳转 /dashboard.html 时被登录拦截器弹回登录页
        session.setAttribute(LoginInterceptor.LOGIN_USER, user.getUsername());

        return ResponseEntity.ok(message("注册成功"));
    }

    /**
     * Java 8 没有 Map.of()，用 singletonMap 构造单键响应体
     */
    private Map<String, String> message(String text) {
        return Collections.singletonMap("message", text);
    }
}
