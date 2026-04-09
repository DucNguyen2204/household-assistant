package com.financeassistant.notification.internal;

import java.io.IOException;

import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;
import org.springframework.web.filter.OncePerRequestFilter;

/**
 * Guards /internal/** endpoints — only services presenting X-Service-Key are allowed.
 */
@Component
public class InternalSecurityFilter extends OncePerRequestFilter {

    private final String serviceKey;

    public InternalSecurityFilter(@Value("${service.key}") String serviceKey) {
        this.serviceKey = serviceKey;
    }

    @Override
    protected boolean shouldNotFilter(HttpServletRequest request) {
        return !request.getRequestURI().startsWith("/internal/");
    }

    @Override
    protected void doFilterInternal(HttpServletRequest request,
                                    HttpServletResponse response,
                                    FilterChain chain) throws ServletException, IOException {
        String key = request.getHeader("X-Service-Key");
        if (!serviceKey.equals(key)) {
            response.sendError(HttpServletResponse.SC_UNAUTHORIZED, "Invalid service key");
            return;
        }
        chain.doFilter(request, response);
    }
}
