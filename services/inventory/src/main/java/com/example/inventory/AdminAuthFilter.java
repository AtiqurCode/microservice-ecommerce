package com.example.inventory;

import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import java.io.IOException;
import org.springframework.http.HttpHeaders;
import org.springframework.web.filter.OncePerRequestFilter;

public class AdminAuthFilter extends OncePerRequestFilter {

    private final AuthGateway auth;

    public AdminAuthFilter(AuthGateway auth) {
        this.auth = auth;
    }

    @Override
    protected boolean shouldNotFilter(HttpServletRequest request) {
        String path = request.getRequestURI();
        return path == null || !path.startsWith("/api/admin");
    }

    @Override
    protected void doFilterInternal(
            HttpServletRequest request,
            HttpServletResponse response,
            FilterChain filterChain
    ) throws ServletException, IOException {
        try {
            auth.requireAdmin(request.getHeader(HttpHeaders.AUTHORIZATION));
        } catch (org.springframework.web.server.ResponseStatusException exception) {
            response.setStatus(exception.getStatusCode().value());
            response.setContentType("application/json");
            String reason = exception.getReason() == null ? "Unauthorized" : exception.getReason();
            response.getWriter().write("{\"message\":\"" + reason + "\"}");
            return;
        }
        filterChain.doFilter(request, response);
    }
}
