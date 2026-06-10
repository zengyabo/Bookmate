package com.bookmate.backend.config;

/**
 * RequestLoggingFilter - 系统配置/组件类
 * Spring 配置、过滤器、WebSocket 处理器或应用入口
 */

import jakarta.servlet.*;
import jakarta.servlet.http.HttpServletRequest;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.core.annotation.Order;
import org.springframework.stereotype.Component;

import java.io.IOException;

@Component
@Order(0)
public class RequestLoggingFilter implements Filter {

    private static final Logger log = LoggerFactory.getLogger(RequestLoggingFilter.class);

    @Override
    public void doFilter(ServletRequest request, ServletResponse response, FilterChain chain)
            throws IOException, ServletException {
        HttpServletRequest req = (HttpServletRequest) request;
        String method = req.getMethod();
        String path = req.getRequestURI();
        String query = req.getQueryString();
        String fullPath = query != null ? path + "?" + query : path;

        // Only log non-GET or api paths to reduce noise
        if (!"GET".equals(method) || path.startsWith("/api/")) {
            log.info("{} {}", method, fullPath);
        }
        chain.doFilter(request, response);
    }
}
