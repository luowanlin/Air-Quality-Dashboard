package com.example.demo.interceptor;

import org.springframework.stereotype.Component;
import org.springframework.web.servlet.HandlerInterceptor;

import javax.servlet.http.HttpServletRequest;
import javax.servlet.http.HttpServletResponse;
import javax.servlet.http.HttpSession;

/**
 * 登录拦截器
 * <p>
 * 规则：session 中存在 LOGIN_USER 即视为已登录；
 * 否则页面请求重定向到登录页，接口请求返回 401 JSON。
 */
@Component
public class LoginInterceptor implements HandlerInterceptor {

    /** session 中存放用户名的 key，登录处与拦截处共用同一常量 */
    public static final String LOGIN_USER = "LOGIN_USER";

    @Override
    public boolean preHandle(HttpServletRequest request, HttpServletResponse response, Object handler)
            throws Exception {

        HttpSession session = request.getSession(false);
        Object loginUser = (session == null) ? null : session.getAttribute(LOGIN_USER);

        // 已登录，放行
        if (loginUser != null) {
            return true;
        }

        String uri = request.getRequestURI();

        // 接口请求：返回 401 JSON。
        // 若也返回 302，fetch 会跟随跳转拿到一段 HTML，前端解析 JSON 时报错，故单独处理。
        if (uri.startsWith("/api/")) {
            response.setStatus(HttpServletResponse.SC_UNAUTHORIZED);
            response.setContentType("application/json;charset=UTF-8");
            response.getWriter().write("{\"message\":\"未登录或登录已失效，请重新登录\"}");
            return false;
        }

        // 页面请求：重定向到登录页
        response.sendRedirect(request.getContextPath() + "/register.html");
        return false;
    }
}
