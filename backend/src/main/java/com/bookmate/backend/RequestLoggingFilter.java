package com.bookmate.backend;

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
