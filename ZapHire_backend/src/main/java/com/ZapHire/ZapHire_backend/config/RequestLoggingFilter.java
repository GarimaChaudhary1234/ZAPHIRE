package com.ZapHire.ZapHire_backend.config;

import jakarta.servlet.*;
import jakarta.servlet.http.*;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;
import org.springframework.web.filter.OncePerRequestFilter;

import java.io.IOException;

@Component
@Slf4j
public class RequestLoggingFilter extends OncePerRequestFilter {

    @Override
    protected void doFilterInternal(HttpServletRequest request,
                                    HttpServletResponse response,
                                    FilterChain filterChain)
            throws ServletException, IOException {

        long startTime = System.currentTimeMillis();

        // Skip swagger and static resources
        String path = request.getRequestURI();
        if (path.contains("swagger") || path.contains("api-docs")
                || path.contains("webjars")) {
            filterChain.doFilter(request, response);
            return;
        }

        try {
            filterChain.doFilter(request, response);
        } finally {
            long duration = System.currentTimeMillis() - startTime;
            int status    = response.getStatus();
            String method = request.getMethod();

            // ✅ Structured log — Splunk can parse these fields
            if (status >= 500) {
                log.error("HTTP {} {} → {} | {}ms",
                        method, path, status, duration);
            } else if (status >= 400) {
                log.warn("HTTP {} {} → {} | {}ms",
                        method, path, status, duration);
            } else {
                log.info("HTTP {} {} → {} | {}ms",
                        method, path, status, duration);
            }
        }
    }
}