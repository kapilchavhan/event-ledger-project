package com.example.gateway.config;

import jakarta.servlet.*;
import jakarta.servlet.http.*;
import org.slf4j.MDC;
import org.springframework.stereotype.Component;

import java.io.IOException;
import java.util.UUID;

@Component
public class TraceFilter implements Filter {
    public static final String TRACE_HEADER = "X-Trace-Id";

    public void doFilter(ServletRequest req, ServletResponse res, FilterChain chain) throws IOException, ServletException {
        HttpServletRequest r = (HttpServletRequest) req;
        HttpServletResponse h = (HttpServletResponse) res;
        String trace = r.getHeader(TRACE_HEADER);
        if (trace == null || trace.isBlank()) trace = UUID.randomUUID().toString();
        MDC.put("traceId", trace);
        h.setHeader(TRACE_HEADER, trace);
        try {
            chain.doFilter(req, res);
        } finally {
            MDC.clear();
        }
    }
}
