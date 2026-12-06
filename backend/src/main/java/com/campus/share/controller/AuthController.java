package com.campus.share.controller;

import com.campus.share.dto.RegisterRequest;
import com.campus.share.dto.LoginRequest;
import com.campus.share.dto.LoginResponse;
import com.campus.share.service.AuthService;
import jakarta.validation.Valid;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
import java.util.Collections;
import java.util.Map;
import java.time.Duration;
import com.campus.share.config.SessionAuthenticationFilter;
import com.campus.share.entity.AuthSession;
import com.campus.share.service.AuthSessionService;
import jakarta.servlet.http.HttpServletRequest;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.*;
import org.springframework.security.web.csrf.CsrfToken;

@RestController
@RequestMapping("/api/auth")
public class AuthController {

    private final AuthService authService;
    private final AuthSessionService sessions;
    private final boolean secure;

    public AuthController(AuthService authService, AuthSessionService sessions,
                          @Value("${app.session.cookie-secure:false}") boolean secure) {
        this.authService = authService; this.sessions = sessions; this.secure = secure;
    }
    private ResponseCookie cookie(String value, long seconds) {
        return ResponseCookie.from(SessionAuthenticationFilter.cookieName(secure), value).httpOnly(true).secure(secure)
                .sameSite("Lax").path(secure ? "/" : "/api").maxAge(Duration.ofSeconds(seconds)).build();
    }
    @GetMapping("/csrf")
    public ResponseEntity<Map<String, String>> csrf(HttpServletRequest request) {
        var token = (CsrfToken) request.getAttribute(CsrfToken.class.getName());
        return ResponseEntity.ok().cacheControl(CacheControl.noStore()).body(Map.of("token", token.getToken()));
    }
    @GetMapping("/session")
    public ResponseEntity<LoginResponse> current(HttpServletRequest request) {
        var session = (AuthSession) request.getAttribute(SessionAuthenticationFilter.SESSION_ATTRIBUTE);
        var user = session.getUser();
        return ResponseEntity.ok().cacheControl(CacheControl.noStore()).body(new LoginResponse(null,
                user.getRole(), user.getId(), user.getTaiKhoan(), user.getTenNguoiDung(), session.getExpiresAt().toEpochMilli()));
    }
    @PostMapping("/logout")
    public ResponseEntity<Void> logout(HttpServletRequest request) {
        sessions.revoke(SessionAuthenticationFilter.secret(request, SessionAuthenticationFilter.cookieName(secure)));
        return ResponseEntity.noContent().cacheControl(CacheControl.noStore())
                .header(HttpHeaders.SET_COOKIE, cookie("", 0).toString()).build();
    }

    @PostMapping("/login")
    public ResponseEntity<LoginResponse> login(@Valid @RequestBody LoginRequest request, HttpServletRequest http) {
        LoginResponse response = authService.login(request);
        sessions.revoke(SessionAuthenticationFilter.secret(http, SessionAuthenticationFilter.cookieName(secure)));
        long seconds = Math.max(1, (response.getExpiresAt() - System.currentTimeMillis()) / 1000);
        return ResponseEntity.ok().cacheControl(CacheControl.noStore())
                .header(HttpHeaders.SET_COOKIE, cookie(response.getToken(), seconds).toString()).body(response);
    }

    @PostMapping("/register")
    public ResponseEntity<?> register(@Valid @RequestBody RegisterRequest request) {
        authService.register(request);
        return ResponseEntity.ok().cacheControl(CacheControl.noStore()).body(Collections.singletonMap("message", "Đăng ký thành công"));
    }
}
