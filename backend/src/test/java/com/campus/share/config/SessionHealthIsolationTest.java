package com.campus.share.config;

import com.campus.share.service.AuthSessionService;
import jakarta.servlet.http.Cookie;
import org.junit.jupiter.api.Test;
import org.springframework.mock.web.MockHttpServletRequest;
import org.springframework.mock.web.MockHttpServletResponse;
import java.util.concurrent.atomic.AtomicInteger;
import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.*;

class SessionHealthIsolationTest {
    @Test void healthProbesNeverLookUpSessionsEvenWhenTheBrowserSendsACookie() throws Exception {
        var sessions = mock(AuthSessionService.class);
        var filter = new SessionAuthenticationFilter(sessions, false);
        var reached = new AtomicInteger();
        for (String method : java.util.List.of("GET", "HEAD")) for (String path : java.util.List.of("live", "ready")) {
            var request = new MockHttpServletRequest(method, "/campus/api/health/" + path);
            request.setContextPath("/campus"); request.setServletPath("/api/health/" + path);
            request.setCookies(new Cookie("CAMPUS_SESSION", "s".repeat(43)));
            filter.doFilter(request, new MockHttpServletResponse(), (req, res) -> reached.incrementAndGet());
        }
        assertThat(reached.get()).isEqualTo(4);
        verifyNoInteractions(sessions);
    }
}
