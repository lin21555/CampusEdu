package com.edu.course.interceptor;

import com.edu.course.util.JwtUtil;
import com.edu.course.util.LoginUser;
import io.jsonwebtoken.Claims;
import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Component;
import org.springframework.web.filter.OncePerRequestFilter;

import java.io.IOException;
import java.util.Collections;

/**
 * JWT 鉴权过滤器
 * - 从 header 读 Authorization: Bearer <token>
 * - 解析成功则把 LoginUser 写入 SecurityContext
 * - 解析失败 / 缺失：放行到 SecurityFilterChain 由其判断（白名单 / 401）
 */
@Slf4j
@Component
@RequiredArgsConstructor
public class JwtAuthenticationFilter extends OncePerRequestFilter {

    private final JwtUtil jwtUtil;

    @Value("${jwt.header}")
    private String headerName;

    @Value("${jwt.prefix}")
    private String headerPrefix;

    @Override
    protected void doFilterInternal(HttpServletRequest request,
                                    HttpServletResponse response,
                                    FilterChain chain) throws ServletException, IOException {
        String header = request.getHeader(headerName);
        if (header == null || !header.startsWith(headerPrefix)) {
            chain.doFilter(request, response);
            return;
        }

        String token = header.substring(headerPrefix.length()).trim();
        try {
            Claims claims = jwtUtil.parse(token);
            Long userId = claims.get("userId", Long.class);
            String username = claims.get("username", String.class);
            String role = claims.get("role", String.class);

            LoginUser loginUser = new LoginUser(userId, username, role);

            // 角色以 "ROLE_" 前缀写入，供 @PreAuthorize("hasRole('ADMIN')") 使用
            UsernamePasswordAuthenticationToken auth = new UsernamePasswordAuthenticationToken(
                    username, null,
                    Collections.singletonList(new SimpleGrantedAuthority("ROLE_" + role))
            );
            auth.setDetails(loginUser);
            SecurityContextHolder.getContext().setAuthentication(auth);
        } catch (Exception e) {
            // token 无效：清空 SecurityContext，让 SecurityFilterChain 走 401
            log.debug("JWT 解析失败: {}", e.getMessage());
            SecurityContextHolder.clearContext();
        }

        chain.doFilter(request, response);
    }
}
