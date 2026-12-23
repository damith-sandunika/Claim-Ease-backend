package lk.acpt.Claim_Ease_Backend.config;

import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import lombok.extern.slf4j.Slf4j;
import org.slf4j.MDC;
import org.springframework.stereotype.Component;
import org.springframework.web.filter.OncePerRequestFilter;

import java.io.IOException;
import java.util.UUID;

/**
 * Attaches a unique X-Trace-Id to every HTTP request/response and SLF4J MDC,
 * and logs slow API calls (> 1500ms) for production observability.
 */
@Slf4j
@Component
public class RequestCorrelationFilter extends OncePerRequestFilter {

    private static final String TRACE_HEADER = "X-Trace-Id";
    private static final long SLOW_REQUEST_MS = 1500L;

    @Override
    protected void doFilterInternal(
            HttpServletRequest request,
            HttpServletResponse response,
            FilterChain filterChain
    ) throws ServletException, IOException {
        String traceId = request.getHeader(TRACE_HEADER);
        if (traceId == null || traceId.isBlank()) {
            traceId = UUID.randomUUID().toString().substring(0, 8);
        }
        MDC.put("traceId", traceId);
        response.setHeader(TRACE_HEADER, traceId);

        long start = System.currentTimeMillis();
        try {
            filterChain.doFilter(request, response);
        } finally {
            long elapsed = System.currentTimeMillis() - start;
            if (elapsed >= SLOW_REQUEST_MS) {
                log.warn("SLOW REQUEST [{} {}] status={} duration={}ms",
                        request.getMethod(), request.getRequestURI(), response.getStatus(), elapsed);
            }
            MDC.clear();
        }
    }
}
