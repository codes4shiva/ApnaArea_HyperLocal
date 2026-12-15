package com.apnaarea.filter;

import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;
import org.springframework.web.filter.OncePerRequestFilter;
import org.springframework.web.util.ContentCachingRequestWrapper;

import java.io.IOException;

/**
 * Wraps all requests in ContentCachingRequestWrapper to allow reading request body multiple times.
 * Must be registered before other filters that need to read the body.
 */
@Component
@RequiredArgsConstructor
public class ContentCachingFilterWrapper extends OncePerRequestFilter {

    @Override
    protected void doFilterInternal(HttpServletRequest request, HttpServletResponse response, FilterChain filterChain)
        throws ServletException, IOException {
        
        // Wrap request to cache the body for multiple reads
        // Buffer size: 8192 bytes (8 KB) - sufficient for typical JSON auth requests
        HttpServletRequest wrappedRequest = new ContentCachingRequestWrapper(request, 8192);
        filterChain.doFilter(wrappedRequest, response);
    }
}
