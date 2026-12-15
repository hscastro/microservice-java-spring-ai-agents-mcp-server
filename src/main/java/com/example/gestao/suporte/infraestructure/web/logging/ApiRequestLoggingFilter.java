package com.example.gestao.suporte.infraestructure.web.logging;

import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import java.io.IOException;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Component;
import org.springframework.web.filter.OncePerRequestFilter;

@Component
public class ApiRequestLoggingFilter extends OncePerRequestFilter {

    private static final Logger logger = LoggerFactory.getLogger(ApiRequestLoggingFilter.class);

    @Override
    protected boolean shouldNotFilter(HttpServletRequest request) {
        String contextPath = request.getContextPath();
        String requestPath = request.getRequestURI().substring(contextPath.length());
        return !requestPath.startsWith("/api/");
    }

    @Override
    protected void doFilterInternal(
            HttpServletRequest request,
            HttpServletResponse response,
            FilterChain filterChain
    ) throws ServletException, IOException {
        long startTime = System.nanoTime();
        String method = request.getMethod();
        String path = request.getRequestURI().substring(request.getContextPath().length());

        try {
            filterChain.doFilter(request, response);
        } catch (IOException | ServletException | RuntimeException exception) {
            long durationMillis = elapsedMillis(startTime);
            logger.error(
                    "HTTP {} {} failed after {} ms with {}",
                    method,
                    path,
                    durationMillis,
                    exception.getClass().getSimpleName()
            );
            throw exception;
        }

        logResponse(method, path, response.getStatus(), elapsedMillis(startTime));
    }

    private void logResponse(String method, String path, int status, long durationMillis) {
        if (status >= HttpServletResponse.SC_INTERNAL_SERVER_ERROR) {
            logger.error("HTTP {} {} completed with status {} in {} ms", method, path, status, durationMillis);
        } else if (status >= HttpServletResponse.SC_BAD_REQUEST) {
            logger.warn("HTTP {} {} completed with status {} in {} ms", method, path, status, durationMillis);
        } else {
            logger.info("HTTP {} {} completed with status {} in {} ms", method, path, status, durationMillis);
        }
    }

    private long elapsedMillis(long startTime) {
        return (System.nanoTime() - startTime) / 1_000_000;
    }
}
