package com.example.Task_Management.observability;

import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;
import org.springframework.web.filter.OncePerRequestFilter;

import java.io.IOException;

/**
 * Writes one structured log line per HTTP request.
 * 2xx/3xx -> INFO, 4xx -> WARN, 5xx -> ERROR, so logs can be filtered by level in Loki/Grafana.
 */
@Slf4j
@Component
public class RequestLoggingFilter extends OncePerRequestFilter {

    @Override
    protected boolean shouldNotFilter(HttpServletRequest request) {
        // Prometheus scrapes /metrics every few seconds; logging those would only be noise
        String path = request.getRequestURI();
        return path.equals("/metrics") || path.equals("/health");
    }

    @Override
    protected void doFilterInternal(HttpServletRequest request, HttpServletResponse response, FilterChain chain)
            throws ServletException, IOException {
        long start = System.nanoTime();
        try {
            chain.doFilter(request, response);
        } finally {
            long durationMs = (System.nanoTime() - start) / 1_000_000;
            int status = response.getStatus();
            String method = request.getMethod();
            String path = request.getRequestURI();

            var event = status >= 500 ? log.atError() : status >= 400 ? log.atWarn() : log.atInfo();
            event.addKeyValue("http_method", method)
                    .addKeyValue("http_path", path)
                    .addKeyValue("http_status", status)
                    .addKeyValue("duration_ms", durationMs)
                    .log("HTTP {} {} -> {} ({} ms)", method, path, status, durationMs);
        }
    }
}
