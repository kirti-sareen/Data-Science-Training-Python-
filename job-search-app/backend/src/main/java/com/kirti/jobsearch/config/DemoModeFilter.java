package com.kirti.jobsearch.config;

import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.springframework.stereotype.Component;
import org.springframework.web.filter.OncePerRequestFilter;

import java.io.IOException;

/**
 * Reads the X-Demo-Mode header sent by the frontend toggle and scopes the
 * request to the demo dataset.
 */
@Component
public class DemoModeFilter extends OncePerRequestFilter {

    public static final String HEADER = "X-Demo-Mode";

    @Override
    protected void doFilterInternal(HttpServletRequest request, HttpServletResponse response,
                                    FilterChain filterChain) throws ServletException, IOException {
        try {
            DemoContext.setDemo("true".equalsIgnoreCase(request.getHeader(HEADER)));
            filterChain.doFilter(request, response);
        } finally {
            DemoContext.clear();
        }
    }
}
