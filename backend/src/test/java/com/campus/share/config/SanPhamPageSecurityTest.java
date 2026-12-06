package com.campus.share.config;

import com.campus.share.entity.NguoiDung;
import com.campus.share.repository.NguoiDungRepository;
import com.campus.share.service.AuthSessionService;
import com.campus.share.entity.AuthSession;
import jakarta.servlet.http.Cookie;
import org.springframework.test.web.servlet.request.MockHttpServletRequestBuilder;
import jakarta.servlet.Filter;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.context.annotation.Bean;
import org.springframework.boot.test.context.TestConfiguration;
import org.springframework.boot.test.context.TestComponent;
import org.springframework.mock.web.MockServletContext;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.context.support.AnnotationConfigWebApplicationContext;
import org.springframework.web.servlet.config.annotation.EnableWebMvc;

import java.util.Optional;

import static org.mockito.Mockito.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.options;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

class SanPhamPageSecurityTest {
    private MockHttpServletRequestBuilder csrfPost(String path) {
        return post(path).cookie(new Cookie("XSRF-TOKEN", "test-csrf")).header("X-XSRF-TOKEN", "test-csrf");
    }
    private AnnotationConfigWebApplicationContext context;
    private MockMvc mvc;

    @BeforeEach
    void setUp() {
        context = new AnnotationConfigWebApplicationContext();
        context.setServletContext(new MockServletContext());
        context.register(SecurityConfig.class, TestConfig.class);
        context.refresh();
        mvc = MockMvcBuilders.webAppContextSetup(context)
                .addFilters(new RequestDiagnosticsFilter(), context.getBean("springSecurityFilterChain", Filter.class)).build();
    }

    @AfterEach
    void tearDown() { context.close(); }

    @Test
    void authenticationThrottleRunsInSecurityChainAndRetainsCorsAndRequestId() throws Exception {
        for (int i = 0; i < 30; i++) {
            mvc.perform(csrfPost("/api/auth/login").header("Origin", "http://localhost:4200"))
                    .andExpect(status().isUnauthorized());
        }
        mvc.perform(csrfPost("/api/auth/login").header("Origin", "http://localhost:4200")
                        .header("X-Forwarded-For", "192.0.2.7"))
                .andExpect(status().isTooManyRequests())
                .andExpect(header().exists("Retry-After"))
                .andExpect(header().exists("X-Request-ID"))
                .andExpect(header().string("Access-Control-Allow-Origin", "http://localhost:4200"))
                .andExpect(jsonPath("$.message").exists());
        mvc.perform(get("/api/san-pham/page")).andExpect(status().isOk());
        for (int i = 0; i < 5; i++) mvc.perform(csrfPost("/api/auth/register")).andExpect(status().isOk());
        mvc.perform(csrfPost("/api/auth/register")).andExpect(status().isTooManyRequests());
    }

    @Test
    void publicPageIsReadableWithoutLogin() throws Exception {
        mvc.perform(get("/api/san-pham/page")).andExpect(status().isOk());
    }

    @Test void csrfProtectsLoginRegistrationAndLogoutAndLegacyBearerCannotAuthenticate() throws Exception {
        for (String path : java.util.List.of("login", "register", "logout")) {
            mvc.perform(post("/api/auth/" + path)).andExpect(status().isForbidden())
                    .andExpect(jsonPath("$.code").value("CSRF_INVALID"));
        }
        mvc.perform(get("/api/san-pham/my-posts/page").header("Authorization", "Bearer legacy-token"))
                .andExpect(status().isUnauthorized());
        mvc.perform(post("/api/auth/login").cookie(new Cookie("XSRF-TOKEN", "one"))
                        .header("X-XSRF-TOKEN", "other"))
                .andExpect(status().isForbidden());
    }

    @Test
    void personalPageCannotFallThroughThePublicProductGetRule() throws Exception {
        mvc.perform(get("/api/san-pham/my-posts/page")).andExpect(status().isUnauthorized())
                .andExpect(header().exists("X-Request-ID"))
                .andExpect(jsonPath("$.message").exists());
    }

    @Test
    void aValidUserTokenCanReadThePersonalPage() throws Exception {
        NguoiDung user = new NguoiDung();
        user.setId(42L);
        user.setTaiKhoan("test-user");
        user.setRole("USER");
        String token = "s".repeat(43);
        when(context.getBean(AuthSessionService.class).authenticate(token)).thenReturn(Optional.of(
                new AuthSession("h".repeat(64), user, java.time.Instant.now().plusSeconds(60))));
        mvc.perform(get("/api/san-pham/my-posts/page").cookie(new Cookie("CAMPUS_SESSION", token)))
                .andExpect(status().isOk()).andExpect(content().string("private"));
        mvc.perform(get("/api/admin/probe").cookie(new Cookie("CAMPUS_SESSION", token)))
                .andExpect(status().isForbidden()).andExpect(jsonPath("$.message").exists());
    }

    @Test
    void invalidBearerIsUnauthorizedForPrivatePage() throws Exception {
        mvc.perform(get("/api/san-pham/my-posts/page").header("Authorization", "Bearer invalid"))
                .andExpect(status().isUnauthorized()).andExpect(jsonPath("$.message").exists());
    }

    @Test
    void allowsDevelopmentPreflightButRejectsUnlistedOrigins() throws Exception {
        mvc.perform(options("/api/auth/login").header("Origin", "http://localhost:4200")
                .header("Access-Control-Request-Method", "POST")
                .header("Access-Control-Request-Headers", "authorization,content-type"))
                .andExpect(status().isOk())
                .andExpect(header().string("Access-Control-Allow-Origin", "http://localhost:4200"));
        mvc.perform(options("/api/auth/login").header("Origin", "https://unlisted.example")
                .header("Access-Control-Request-Method", "POST"))
                .andExpect(status().isForbidden())
                .andExpect(header().doesNotExist("Access-Control-Allow-Origin"));
    }

    @Test
    void configuredProductionOriginIsAllowedAndLocalhostIsRejected() throws Exception {
        try (var production = new AnnotationConfigWebApplicationContext()) {
            production.setServletContext(new MockServletContext());
            org.springframework.test.context.support.TestPropertySourceUtils.addInlinedPropertiesToEnvironment(
                    production, "app.cors.allowed-origins=https://campus.example");
            production.register(SecurityConfig.class, TestConfig.class);
            production.refresh();
            var productionMvc = MockMvcBuilders.webAppContextSetup(production)
                    .addFilters(production.getBean("springSecurityFilterChain", Filter.class)).build();
            productionMvc.perform(options("/api/auth/login").header("Origin", "https://campus.example")
                    .header("Access-Control-Request-Method", "POST"))
                    .andExpect(status().isOk())
                    .andExpect(header().string("Access-Control-Allow-Origin", "https://campus.example"));
            productionMvc.perform(options("/api/auth/login").header("Origin", "http://localhost:4200")
                    .header("Access-Control-Request-Method", "POST"))
                    .andExpect(status().isForbidden())
                    .andExpect(header().doesNotExist("Access-Control-Allow-Origin"));
        }
    }

    @Test
    void productionUsesHostPrefixedCookiesAndRejectsDevelopmentCookieFallback() throws Exception {
        try (var production = new AnnotationConfigWebApplicationContext()) {
            production.setServletContext(new MockServletContext());
            org.springframework.test.context.support.TestPropertySourceUtils.addInlinedPropertiesToEnvironment(
                    production, "app.session.cookie-secure=true");
            production.register(SecurityConfig.class, TestConfig.class); production.refresh();
            var secureMvc = MockMvcBuilders.webAppContextSetup(production)
                    .addFilters(production.getBean("springSecurityFilterChain", Filter.class)).build();
            secureMvc.perform(get("/api/auth/csrf")).andExpect(status().isOk())
                    .andExpect(header().string("Set-Cookie", org.hamcrest.Matchers.allOf(
                            org.hamcrest.Matchers.startsWith("__Host-XSRF-TOKEN="),
                            org.hamcrest.Matchers.containsString("Secure"),
                            org.hamcrest.Matchers.containsString("Path=/;"))));
            var user = new NguoiDung(); user.setTaiKhoan("test-user"); user.setRole("USER");
            String secret = "s".repeat(43);
            when(production.getBean(AuthSessionService.class).authenticate(secret)).thenReturn(Optional.of(
                    new AuthSession("h".repeat(64), user, java.time.Instant.now().plusSeconds(60))));
            secureMvc.perform(get("/api/san-pham/my-posts/page").cookie(new Cookie("CAMPUS_SESSION", secret)))
                    .andExpect(status().isUnauthorized());
            secureMvc.perform(get("/api/san-pham/my-posts/page").cookie(new Cookie("__Host-CAMPUS_SESSION", secret)))
                    .andExpect(status().isOk());
        }
    }

    @TestConfiguration
    @EnableWebMvc
    static class TestConfig {
        @Bean NguoiDungRepository users() { return mock(NguoiDungRepository.class); }
        @Bean AuthSessionService sessions() { return mock(AuthSessionService.class); }
        @Bean ProbeController probe() { return new ProbeController(); }
    }

    @RestController
    @TestComponent
    static class ProbeController {
        @GetMapping("/api/auth/csrf") java.util.Map<String, String> csrf(jakarta.servlet.http.HttpServletRequest request) {
            var token = (org.springframework.security.web.csrf.CsrfToken) request.getAttribute(
                    org.springframework.security.web.csrf.CsrfToken.class.getName());
            return java.util.Map.of("token", token.getToken());
        }
        @PostMapping("/api/auth/login") ResponseEntity<String> login() { return ResponseEntity.status(401).body("denied"); }
        @PostMapping("/api/auth/register") String register() { return "registered"; }
        @GetMapping("/api/san-pham/page") String publicPage() { return "public"; }
        @GetMapping("/api/san-pham/my-posts/page") String personalPage() { return "private"; }
    }
}
