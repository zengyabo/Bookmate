package com.bookmate.backend.config;

/**
 * TokenFilter - 系统配置/组件类
 * Spring 配置、过滤器、WebSocket 处理器或应用入口
 */

import com.bookmate.backend.util.JwtUtil;
import com.fasterxml.jackson.databind.ObjectMapper;
import io.jsonwebtoken.Claims;
import io.jsonwebtoken.ExpiredJwtException;
import io.jsonwebtoken.JwtException;
import jakarta.servlet.*;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.springframework.core.annotation.Order;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Component;

import java.io.IOException;
import java.util.List;
import java.util.Map;

@Component
@Order(1)
public class TokenFilter implements Filter {

    private static final String AUTH_HEADER = "Authorization";
    private static final String BEARER_PREFIX = "Bearer ";
    private static final String USER_ID_ATTR = "authenticatedUserId";
    private static final String USER_ROLE_ATTR = "authenticatedUserRole";

    private final JwtUtil jwtUtil;

    public TokenFilter(JwtUtil jwtUtil) {
        this.jwtUtil = jwtUtil;
    }

    @Override
    public void doFilter(ServletRequest request, ServletResponse response, FilterChain chain)
            throws IOException, ServletException {

        HttpServletRequest req = (HttpServletRequest) request;
        HttpServletResponse res = (HttpServletResponse) response;

        String authHeader = req.getHeader(AUTH_HEADER);

        if (authHeader != null && authHeader.startsWith(BEARER_PREFIX)) {
            String token = authHeader.substring(7).trim();
            try {
                Claims claims = jwtUtil.validateToken(token);
                Long userId = jwtUtil.getUserId(claims);
                String role = jwtUtil.getRole(claims);

                // Set request attributes for backward compatibility with controllers
                req.setAttribute(USER_ID_ATTR, userId);
                req.setAttribute(USER_ROLE_ATTR, role);

                // Set Spring Security SecurityContext so SecurityConfig role checks work
                List<SimpleGrantedAuthority> authorities = List.of(
                        new SimpleGrantedAuthority("ROLE_" + role.toUpperCase())
                );
                UsernamePasswordAuthenticationToken auth =
                        new UsernamePasswordAuthenticationToken(userId, null, authorities);
                SecurityContextHolder.getContext().setAuthentication(auth);
            } catch (ExpiredJwtException e) {
                sendError(res, 401, "登录已过期，请重新登录");
                return;
            } catch (JwtException e) {
                sendError(res, 401, "Token无效");
                return;
            }
        }

        try {
            chain.doFilter(request, response);
        } finally {
            SecurityContextHolder.clearContext();
        }
    }

    private final ObjectMapper objectMapper = new ObjectMapper();

    private void sendError(HttpServletResponse res, int status, String message) throws IOException {
        res.setStatus(status);
        res.setContentType("application/json;charset=UTF-8");
        Map<String, Object> body = Map.of("success", false, "data", null, "message", message);
        res.getWriter().write(objectMapper.writeValueAsString(body));
    }
}
