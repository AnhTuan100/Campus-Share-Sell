package com.campus.share.config;

import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.springframework.web.filter.OncePerRequestFilter;

import java.io.IOException;
import java.util.ArrayDeque;
import java.util.HashMap;
import java.util.Map;
import java.util.Objects;
import java.util.concurrent.TimeUnit;
import java.util.function.LongSupplier;

/** Limits authentication work per servlet peer; never trusts forwarded headers. */
final class AuthRateLimitFilter extends OncePerRequestFilter {
    private record Key(String address, boolean registration) {}
    private final Map<Key, ArrayDeque<Long>> attempts = new HashMap<>();
    private final int loginLimit;
    private final int registerLimit;
    private final int maxEntries;
    private final int windowSeconds;
    private final long windowNanos;
    private final LongSupplier clock;
    private long lastSweep;

    AuthRateLimitFilter(int loginLimit, int registerLimit, int windowSeconds, int maxEntries,
                        LongSupplier clock) {
        if (loginLimit <= 0 || registerLimit <= 0 || windowSeconds <= 0 || maxEntries <= 0) {
            throw new IllegalArgumentException("Authentication rate limits must be positive");
        }
        this.loginLimit = loginLimit;
        this.registerLimit = registerLimit;
        this.windowSeconds = windowSeconds;
        this.windowNanos = TimeUnit.SECONDS.toNanos(windowSeconds);
        this.maxEntries = maxEntries;
        this.clock = Objects.requireNonNull(clock);
        this.lastSweep = clock.getAsLong();
    }

    @Override
    protected void doFilterInternal(HttpServletRequest request, HttpServletResponse response,
                                    FilterChain chain) throws ServletException, IOException {
        String path = request.getServletPath();
        if (path.isEmpty()) path = request.getRequestURI().substring(request.getContextPath().length());
        if (!"POST".equals(request.getMethod())
                || !(path.equals("/api/auth/login") || path.equals("/api/auth/register"))) {
            chain.doFilter(request, response);
            return;
        }
        boolean registration = path.equals("/api/auth/register");
        int retryAfter = admit(new Key(request.getRemoteAddr(), registration));
        if (retryAfter == 0) {
            chain.doFilter(request, response);
            return;
        }
        response.setStatus(429);
        response.setContentType("application/json;charset=UTF-8");
        response.setHeader("Retry-After", Integer.toString(retryAfter));
        response.setHeader("Cache-Control", "no-store");
        response.getWriter().write("{\"message\":\"Quá nhiều yêu cầu. Vui lòng thử lại sau.\"}");
    }

    // Only admission holds the lock; hashing, SQL and response writing happen outside it.
    private synchronized int admit(Key key) {
        long now = clock.getAsLong();
        // Reclaim idle peers without a timer/thread or a full scan on every request.
        if (now - lastSweep >= TimeUnit.SECONDS.toNanos(1)) {
            attempts.values().removeIf(times -> now - times.peekLast() >= windowNanos);
            lastSweep = now;
        }
        var times = attempts.get(key);
        if (times == null) {
            if (attempts.size() >= maxEntries) return windowSeconds;
            times = new ArrayDeque<>();
            attempts.put(key, times);
        }
        while (!times.isEmpty() && now - times.peekFirst() >= windowNanos) times.removeFirst();
        int limit = key.registration() ? registerLimit : loginLimit;
        if (times.size() >= limit) {
            long remaining = windowNanos - (now - times.peekFirst());
            return (int) Math.max(1, (remaining + TimeUnit.SECONDS.toNanos(1) - 1)
                    / TimeUnit.SECONDS.toNanos(1));
        }
        times.addLast(now);
        return 0;
    }
}
