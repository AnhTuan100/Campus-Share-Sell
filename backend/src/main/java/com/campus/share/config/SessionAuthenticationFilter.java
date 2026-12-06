package com.campus.share.config;

import com.campus.share.service.AuthSessionService;
import jakarta.servlet.*;
import jakarta.servlet.http.*;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.web.filter.OncePerRequestFilter;
import java.io.IOException;
import java.util.List;

public final class SessionAuthenticationFilter extends OncePerRequestFilter {
    public static final String COOKIE = "CAMPUS_SESSION";
    public static final String SESSION_ATTRIBUTE = SessionAuthenticationFilter.class.getName() + ".session";
    private final AuthSessionService sessions;
    private final String cookieName;
    public static String cookieName(boolean secure) { return secure ? "__Host-CAMPUS_SESSION" : COOKIE; }
    public SessionAuthenticationFilter(AuthSessionService sessions, boolean secure) {
        this.sessions = sessions; this.cookieName = cookieName(secure);
    }
    public static String secret(HttpServletRequest request, String name) {
        String result = null;
        if (request.getCookies() != null) for (Cookie cookie : request.getCookies()) {
            if (name.equals(cookie.getName())) {
                if (result != null) return null;
                result = cookie.getValue();
            }
        }
        return result;
    }
    @Override protected void doFilterInternal(HttpServletRequest request, HttpServletResponse response,
                                               FilterChain chain) throws ServletException, IOException {
        String path = request.getServletPath();
        if (path.isEmpty()) path = request.getRequestURI().substring(request.getContextPath().length());
        if (("GET".equals(request.getMethod()) || "HEAD".equals(request.getMethod()))
                && (path.equals("/api/health/live") || path.equals("/api/health/ready"))) {
            chain.doFilter(request, response);
            return;
        }
        sessions.authenticate(secret(request, cookieName)).ifPresent(session -> {
            var user = session.getUser();
            var auth = new UsernamePasswordAuthenticationToken(user.getTaiKhoan(), null,
                    List.of(new SimpleGrantedAuthority("ROLE_" + user.getRole())));
            SecurityContextHolder.getContext().setAuthentication(auth);
            request.setAttribute(SESSION_ATTRIBUTE, session);
        });
        chain.doFilter(request, response);
    }
}
