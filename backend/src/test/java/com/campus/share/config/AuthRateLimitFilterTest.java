package com.campus.share.config;

import org.junit.jupiter.api.Test;
import org.springframework.mock.web.MockHttpServletRequest;
import org.springframework.mock.web.MockHttpServletResponse;

import java.util.ArrayList;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.concurrent.atomic.AtomicLong;

import static org.assertj.core.api.Assertions.*;

class AuthRateLimitFilterTest {
    private final AtomicLong time = new AtomicLong();
    private final AtomicInteger reached = new AtomicInteger();

    private MockHttpServletResponse request(AuthRateLimitFilter filter, String method, String path,
                                            String ip, String forwarded) throws Exception {
        var request = new MockHttpServletRequest(method, path);
        request.setServletPath(path);
        request.setRemoteAddr(ip);
        if (forwarded != null) {
            request.addHeader("X-Forwarded-For", forwarded);
            request.addHeader("Forwarded", "for=" + forwarded);
        }
        var response = new MockHttpServletResponse();
        filter.doFilter(request, response, (req, res) -> reached.incrementAndGet());
        return response;
    }

    @Test void rejectsBeforeDownstreamWorkAndDoesNotTrustForwardedHeaders() throws Exception {
        var filter = new AuthRateLimitFilter(2, 1, 60, 10, time::get);
        request(filter, "POST", "/api/auth/login", "127.0.0.1", "192.0.2.1");
        request(filter, "POST", "/api/auth/login", "127.0.0.1", "192.0.2.2");
        var rejected = request(filter, "POST", "/api/auth/login", "127.0.0.1", "192.0.2.3");
        assertThat(reached.get()).isEqualTo(2);
        assertThat(rejected.getStatus()).isEqualTo(429);
        assertThat(rejected.getHeader("Retry-After")).isEqualTo("60");
        assertThat(rejected.getHeader("Cache-Control")).isEqualTo("no-store");
        assertThat(rejected.getContentType()).startsWith("application/json");
        assertThat(rejected.getContentAsString()).contains("message").doesNotContain("127.0.0.1", "192.0.2");
    }

    @Test void isolatesRegistrationAndOtherIpsAndDoesNotThrottleHealthOrPreflight() throws Exception {
        var filter = new AuthRateLimitFilter(1, 1, 60, 10, time::get);
        request(filter, "POST", "/api/auth/login", "127.0.0.1", null);
        assertThat(request(filter, "POST", "/api/auth/register", "127.0.0.1", null).getStatus()).isEqualTo(200);
        assertThat(request(filter, "POST", "/api/auth/login", "127.0.0.2", null).getStatus()).isEqualTo(200);
        assertThat(request(filter, "POST", "/api/auth/register", "127.0.0.1", null).getStatus()).isEqualTo(429);
        request(filter, "OPTIONS", "/api/auth/login", "127.0.0.1", null);
        request(filter, "GET", "/api/health/ready", "127.0.0.1", null);
        assertThat(request(filter, "POST", "/api/auth/logout", "127.0.0.1", null).getStatus()).isEqualTo(200);
        assertThat(reached.get()).isEqualTo(6);
    }

    @Test void usesSlidingExpiryAndBlockedRequestsDoNotExtendTheWindow() throws Exception {
        var filter = new AuthRateLimitFilter(2, 1, 60, 10, time::get);
        request(filter, "POST", "/api/auth/login", "ip", null);
        time.set(TimeUnit.SECONDS.toNanos(30));
        request(filter, "POST", "/api/auth/login", "ip", null);
        time.set(TimeUnit.SECONDS.toNanos(59) + 1);
        assertThat(request(filter, "POST", "/api/auth/login", "ip", null).getHeader("Retry-After")).isEqualTo("1");
        time.set(TimeUnit.SECONDS.toNanos(60));
        assertThat(request(filter, "POST", "/api/auth/login", "ip", null).getStatus()).isEqualTo(200);
        assertThat(request(filter, "POST", "/api/auth/login", "ip", null).getStatus()).isEqualTo(429);
        time.set(TimeUnit.SECONDS.toNanos(90));
        assertThat(request(filter, "POST", "/api/auth/login", "ip", null).getStatus()).isEqualTo(200);
    }

    @Test void doesNotEvictLiveBudgetsWhenCapacityIsFullAndReclaimsExpiredEntries() throws Exception {
        var filter = new AuthRateLimitFilter(1, 1, 60, 2, time::get);
        request(filter, "POST", "/api/auth/login", "a", null);
        request(filter, "POST", "/api/auth/login", "b", null);
        assertThat(request(filter, "POST", "/api/auth/login", "c", null).getStatus()).isEqualTo(429);
        assertThat(request(filter, "POST", "/api/auth/login", "a", null).getStatus()).isEqualTo(429);
        time.set(TimeUnit.SECONDS.toNanos(60));
        assertThat(request(filter, "POST", "/api/auth/login", "c", null).getStatus()).isEqualTo(200);
        assertThat(request(filter, "POST", "/api/auth/login", "d", null).getStatus()).isEqualTo(200);
    }

    @Test void concurrentRequestsCannotOverspendTheBudget() throws Exception {
        var filter = new AuthRateLimitFilter(5, 1, 60, 10, time::get);
        var start = new CountDownLatch(1);
        try (var executor = Executors.newFixedThreadPool(16)) {
            var results = new ArrayList<Future<Integer>>();
            for (int i = 0; i < 32; i++) results.add(executor.submit(() -> {
                if (!start.await(5, TimeUnit.SECONDS)) throw new IllegalStateException("Test barrier timeout");
                return request(filter, "POST", "/api/auth/login", "same-ip", null).getStatus();
            }));
            start.countDown();
            int allowed = 0;
            for (var result : results) if (result.get(5, TimeUnit.SECONDS) == 200) allowed++;
            assertThat(allowed).isEqualTo(5);
            assertThat(reached.get()).isEqualTo(5);
        }
    }

    @Test void invalidConfigurationFailsClosedAtStartup() {
        assertThatIllegalArgumentException().isThrownBy(() -> new AuthRateLimitFilter(0, 1, 60, 10, time::get));
        assertThatIllegalArgumentException().isThrownBy(() -> new AuthRateLimitFilter(1, -1, 60, 10, time::get));
        assertThatIllegalArgumentException().isThrownBy(() -> new AuthRateLimitFilter(1, 1, 0, 10, time::get));
        assertThatIllegalArgumentException().isThrownBy(() -> new AuthRateLimitFilter(1, 1, 60, 0, time::get));
    }

    @Test void servletDecodedPathAndContextPathCannotBypassTheBudget() throws Exception {
        var filter = new AuthRateLimitFilter(1, 1, 60, 10, time::get);
        request(filter, "POST", "/api/auth/login", "ip", null);
        var encoded = new MockHttpServletRequest("POST", "/campus/api/auth/%6cogin");
        encoded.setContextPath("/campus");
        encoded.setServletPath("/api/auth/login");
        encoded.setRemoteAddr("ip");
        var response = new MockHttpServletResponse();
        filter.doFilter(encoded, response, (req, res) -> reached.incrementAndGet());
        assertThat(response.getStatus()).isEqualTo(429);
        assertThat(reached.get()).isEqualTo(1);
    }
}
