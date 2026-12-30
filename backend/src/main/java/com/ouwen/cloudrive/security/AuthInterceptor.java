package com.ouwen.cloudrive.security;

import org.springframework.stereotype.Component;
import org.springframework.web.servlet.HandlerInterceptor;

import com.ouwen.cloudrive.common.BizException;
import com.ouwen.cloudrive.common.UserContext;

import io.jsonwebtoken.Claims;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import lombok.RequiredArgsConstructor;

/** 登录拦截器：校验 Authorization: Bearer <token>，把用户写入上下文。 */
@Component
@RequiredArgsConstructor
public class AuthInterceptor implements HandlerInterceptor {

    private final JwtUtil jwtUtil;

    @Override
    public boolean preHandle(HttpServletRequest request, HttpServletResponse response, Object handler) {
        if ("OPTIONS".equalsIgnoreCase(request.getMethod())) {
            return true;
        }
        String header = request.getHeader("Authorization");
        String token = (header != null && header.startsWith("Bearer "))
                ? header.substring(7).trim() : null;
        // <video> 标签无法带 Authorization 头，流式播放接口允许 ?access_token= 传 token。
        if (token == null && request.getRequestURI().endsWith("/stream")) {
            token = request.getParameter("access_token");
        }
        if (token == null || token.isBlank()) {
            throw BizException.unauthorized("未登录或登录已过期");
        }
        Claims claims = jwtUtil.parse(token);
        UserContext.set(Long.valueOf(claims.getSubject()), claims.get("username", String.class));
        return true;
    }

    @Override
    public void afterCompletion(HttpServletRequest request, HttpServletResponse response,
                                Object handler, Exception ex) {
        UserContext.clear();
    }
}
