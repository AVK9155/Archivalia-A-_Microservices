package com.archivalia.book.config;

import jakarta.servlet.*;
import jakarta.servlet.http.HttpServletResponse;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.core.Ordered;
import org.springframework.core.annotation.Order;
import org.springframework.stereotype.Component;

import java.io.IOException;

/**
 * Filter that attaches the server port and instance ID to every HTTP response.
 * This makes client-side load balancing via API Gateway (Round Robin) directly visible
 * in response headers (e.g., Postman / DevTools).
 */
@Component
@Order(Ordered.HIGHEST_PRECEDENCE)
public class InstancePortFilter implements Filter {

    @Value("${server.port:8081}")
    private String serverPort;

    @Value("${spring.application.name:BOOK-SERVICE}")
    private String appName;

    @Override
    public void doFilter(ServletRequest request, ServletResponse response, FilterChain chain)
            throws IOException, ServletException {
        if (response instanceof HttpServletResponse httpResponse) {
            httpResponse.setHeader("X-Served-By-Port", serverPort);
            httpResponse.setHeader("X-Instance-Id", appName + ":" + serverPort);
        }
        chain.doFilter(request, response);
    }
}

