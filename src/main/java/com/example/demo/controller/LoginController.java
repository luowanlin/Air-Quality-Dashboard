package com.example.demo.controller;

import com.example.demo.entity.User;
import com.example.demo.interceptor.LoginInterceptor;
import com.example.demo.mapper.UserMapper;
import com.example.demo.service.LoginAttemptService;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import javax.servlet.http.HttpSession;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.Map;

/**
 * 登录接口
 * <p>
 * 说明：按项目要求不使用 Spring Security、不做 BCrypt 加密，
 * 密码为明文比对，仅适合教学 / 毕业设计演示，请勿用于生产环境。
 */
@RestController
@RequestMapping("/api")
public class LoginController {

    private static final Logger log = LoggerFactory.getLogger(LoginController.class);

    private final UserMapper userMapper;
    private final PasswordEncoder passwordEncoder;
    private final LoginAttemptService attemptService;

    public LoginController(UserMapper userMapper,
                           PasswordEncoder passwordEncoder,
                           LoginAttemptService attemptService) {
        this.userMapper = userMapper;
        this.passwordEncoder = passwordEncoder;
        this.attemptService = attemptService;
    }

    /**
     * 用户登录
     * <p>
     * 200 - 登录成功：{"message":"登录成功","username":"xxx"}
     * 401 - 账号或密码错误：{"message":"用户名或密码错误"}
     * 400 - 参数为空：{"message":"用户名和密码不能为空"}
     */
    @PostMapping("/login")
    public ResponseEntity<Map<String, String>> login(@RequestBody User request, HttpSession session) {
        String username = request.getUsername() == null ? "" : request.getUsername().trim();
        String password = request.getPassword() == null ? "" : request.getPassword();

        if (username.isEmpty() || password.isEmpty()) {
            return ResponseEntity.badRequest().body(message("用户名和密码不能为空"));
        }

        // 先判断是否已被锁定，锁定期间不再查库校验
        if (attemptService.isLocked(username)) {
            return ResponseEntity.status(HttpStatus.TOO_MANY_REQUESTS)
                    .body(message("登录失败次数过多，账号已锁定 "
                            + attemptService.remainingMinutes(username) + " 分钟，请稍后再试"));
        }

        User user = userMapper.selectByUsername(username);
        if (user == null || !matches(password, user.getPassword())) {
            // 账号不存在与密码错误返回同一提示，避免暴露用户名是否已注册
            int left = attemptService.onFailure(username);
            String tip = left > 0
                    ? "用户名或密码错误，还可尝试 " + left + " 次"
                    : "用户名或密码错误，失败次数过多，账号已锁定 15 分钟";
            return ResponseEntity.status(HttpStatus.UNAUTHORIZED).body(message(tip));
        }

        // 登录成功，清空失败计数
        attemptService.onSuccess(username);

        // 历史明文账号：本次校验已通过，顺手把明文密码升级为 BCrypt 哈希
        upgradeIfLegacy(user, password);

        // 登录成功：把用户名写入 session，拦截器据此判断登录状态
        session.setAttribute(LoginInterceptor.LOGIN_USER, user.getUsername());
        session.setMaxInactiveInterval(30 * 60);   // 30 分钟无操作自动失效

        Map<String, String> body = new LinkedHashMap<>();
        body.put("message", "登录成功");
        body.put("username", user.getUsername());
        return ResponseEntity.ok(body);
    }

    /**
     * 退出登录：销毁 session
     */
    @PostMapping("/logout")
    public ResponseEntity<Map<String, String>> logout(HttpSession session) {
        session.invalidate();
        return ResponseEntity.ok(message("已退出登录"));
    }

    /**
     * 校验密码：库里是 BCrypt 哈希就交给 matches 比对，
     * 否则按明文比较，兼容早期入库的账号
     */
    private boolean matches(String rawPassword, String storedPassword) {
        if (storedPassword == null || storedPassword.isEmpty()) {
            return false;
        }
        if (isBcrypt(storedPassword)) {
            return passwordEncoder.matches(rawPassword, storedPassword);
        }
        return storedPassword.equals(rawPassword);
    }

    /**
     * 是否 BCrypt 哈希（历史明文数据没有这个前缀）
     */
    private boolean isBcrypt(String storedPassword) {
        return storedPassword.startsWith("$2a$")
                || storedPassword.startsWith("$2b$")
                || storedPassword.startsWith("$2y$");
    }

    /**
     * 明文密码自动升级为 BCrypt 哈希
     * <p>
     * 只在登录成功且库里仍是明文时执行；升级失败不影响本次登录，下次登录会再试。
     */
    private void upgradeIfLegacy(User user, String rawPassword) {
        String stored = user.getPassword();
        if (stored == null || stored.isEmpty() || isBcrypt(stored)) {
            return;
        }
        try {
            String hashed = passwordEncoder.encode(rawPassword);
            userMapper.updatePassword(user.getId(), hashed);
            user.setPassword(hashed);
            log.info("已将账号 {} 的明文密码升级为 BCrypt", user.getUsername());
        } catch (Exception e) {
            // 升级失败不能影响登录本身
            log.warn("账号 {} 的密码升级失败", user.getUsername(), e);
        }
    }

    private Map<String, String> message(String text) {
        return Collections.singletonMap("message", text);
    }
}
