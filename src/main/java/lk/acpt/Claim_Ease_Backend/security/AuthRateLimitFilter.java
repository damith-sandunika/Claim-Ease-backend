package lk.acpt.Claim_Ease_Backend.security;

import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.MediaType;
import org.springframework.stereotype.Component;
import org.springframework.web.filter.OncePerRequestFilter;

import java.io.IOException;
import java.time.Instant;
import java.util.ArrayDeque;
import java.util.Deque;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

/**
 * Sliding-window IP rate limiter protecting sensitive auth, OTP, and AI endpoints:
 * - /api/v1/auth/login, /register, /google: 15 req / 60s
 * - /api/v1/auth/forgot-password: 5 req / 10 min (prevents SMSGo bombing)
 * - /api/v1/auth/reset-password: 8 req / 10 min (prevents OTP brute-force)
 * - /api/v1/ai/**: 20 req / 60s (prevents OpenAI/Gemini bill abuse)
 */
@Slf4j
@Component
public class AuthRateLimitFilter extends OncePerRequestFilter {

    private final Map<String, Deque<Long>> requestWindows = new ConcurrentHashMap<>();

    @Override
    protected boolean shouldNotFilter(HttpServletRequest request) {
        if (!"POST".equalsIgnoreCase(request.getMethod())) return true;
        String path = request.getRequestURI();
        return !(path.equals("/api/v1/auth/login")
                || path.equals("/api/v1/auth/register")
                || path.equals("/api/v1/auth/google")
                || path.equals("/api/v1/auth/forgot-password")
                || path.equals("/api/v1/auth/reset-password")
                || path.startsWith("/api/v1/ai/"));
    }

    @Override
    protected void doFilterInternal(
            HttpServletRequest request,
            HttpServletResponse response,
            FilterChain filterChain
    ) throws ServletException, IOException {
        String path = request.getRequestURI();
        String ip = resolveClientIp(request);

        String bucket;
        int maxRequests;
        long windowMs;

        if ("/api/v1/auth/forgot-password".equals(path)) {
            bucket = "otp_req:" + ip;
            maxRequests = 5;
            windowMs = 600_000L; // 10 min
        } else if ("/api/v1/auth/reset-password".equals(path)) {
            bucket = "otp_verify:" + ip;
            maxRequests = 8;
            windowMs = 600_000L; // 10 min
        } else if (path.startsWith("/api/v1/ai/")) {
            bucket = "ai:" + ip;
            maxRequests = 20;
            windowMs = 60_000L; // 1 min
        } else {
            bucket = "auth:" + ip;
            maxRequests = 15;
            windowMs = 60_000L; // 1 min
        }

        long now = System.currentTimeMillis();
        Deque<Long> timestamps = requestWindows.computeIfAbsent(bucket, k -> new ArrayDeque<>());
        boolean allowed;
        synchronized (timestamps) {
            while (!timestamps.isEmpty() && now - timestamps.peekFirst() > windowMs) {
                timestamps.pollFirst();
            }
            if (timestamps.size() < maxRequests) {
                timestamps.addLast(now);
                allowed = true;
            } else {
                allowed = false;
            }
        }

        if (!allowed) {
            log.warn("Rate limit exceeded for IP={} on {} (bucket={})", ip, path, bucket);
            response.setStatus(429);
            response.setContentType(MediaType.APPLICATION_JSON_VALUE);
            response.getWriter().write(
                    "{\"success\":false,\"message\":\"Too many requests. Please wait a moment and try again.\",\"timestamp\":\""
                            + Instant.now() + "\"}"
            );
            return;
        }

        filterChain.doFilter(request, response);
    }

    private String resolveClientIp(HttpServletRequest request) {
        String forwarded = request.getHeader("X-Forwarded-For");
        if (forwarded != null && !forwarded.isBlank()) {
            return forwarded.split(",")[0].trim();
        }
        return request.getRemoteAddr();
    }
}
