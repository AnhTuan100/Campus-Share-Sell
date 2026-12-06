package com.campus.share.config;

import com.campus.share.service.AuthSessionService;
import org.springframework.security.web.csrf.CookieCsrfTokenRepository;
import org.springframework.security.web.csrf.CsrfTokenRequestAttributeHandler;
import lombok.RequiredArgsConstructor;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.http.HttpMethod;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.annotation.web.configuration.EnableWebSecurity;
import org.springframework.security.config.annotation.web.configurers.AbstractHttpConfigurer;
import org.springframework.security.config.http.SessionCreationPolicy;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.security.web.SecurityFilterChain;
import org.springframework.security.web.authentication.UsernamePasswordAuthenticationFilter;
import org.springframework.web.cors.CorsConfiguration;
import org.springframework.web.cors.CorsConfigurationSource;
import org.springframework.web.cors.UrlBasedCorsConfigurationSource;

import java.util.List;
import java.util.Arrays;
import java.net.URI;

@Configuration
@EnableWebSecurity
@RequiredArgsConstructor
public class SecurityConfig {

    private final AuthSessionService sessions;

    @Value("${app.cors.allowed-origins:http://localhost:4200}")
    private String allowedOrigins;

    @Bean
    public CorsConfigurationSource corsConfigurationSource() {
        CorsConfiguration config = new CorsConfiguration();
        config.setAllowedOrigins(parseAllowedOrigins(allowedOrigins));
        config.setAllowedMethods(List.of("GET", "POST", "PUT", "DELETE", "OPTIONS"));
        config.setAllowedHeaders(List.of("*"));
        config.setExposedHeaders(List.of(RequestDiagnosticsFilter.HEADER, "X-Chat-History-Limit", "Link"));
        config.setAllowCredentials(true);

        UrlBasedCorsConfigurationSource source = new UrlBasedCorsConfigurationSource();
        source.registerCorsConfiguration("/**", config);
        return source;
    }

    @Bean
    public SecurityFilterChain securityFilterChain(HttpSecurity http,
            @Value("${app.auth.rate-limit.login-requests:30}") int loginLimit,
            @Value("${app.auth.rate-limit.register-requests:5}") int registerLimit,
            @Value("${app.auth.rate-limit.window-seconds:60}") int windowSeconds,
            @Value("${app.auth.rate-limit.max-entries:10000}") int maxEntries,
            @Value("${app.session.cookie-secure:false}") boolean cookieSecure) throws Exception {
        var csrfRepository = CookieCsrfTokenRepository.withHttpOnlyFalse();
        csrfRepository.setCookieName(cookieSecure ? "__Host-XSRF-TOKEN" : "XSRF-TOKEN");
        csrfRepository.setCookieCustomizer(cookie -> cookie.path("/").sameSite("Lax").secure(cookieSecure));
        return http
                .csrf(csrf -> csrf.csrfTokenRepository(csrfRepository)
                        .csrfTokenRequestHandler(new CsrfTokenRequestAttributeHandler()))
                .cors(cors -> cors.configurationSource(corsConfigurationSource()))
                .httpBasic(AbstractHttpConfigurer::disable)
                .formLogin(AbstractHttpConfigurer::disable)
                .logout(AbstractHttpConfigurer::disable)
                .exceptionHandling(errors -> errors
                        .authenticationEntryPoint((request, response, exception) -> {
                            response.setStatus(401);
                            response.setHeader("Cache-Control", "no-store");
                            response.setContentType("application/json;charset=UTF-8");
                            response.getWriter().write("{\"message\":\"Bạn cần đăng nhập để thực hiện thao tác này\"}");
                        })
                        .accessDeniedHandler((request, response, exception) -> {
                            response.setStatus(403);
                            response.setContentType("application/json;charset=UTF-8");
                            response.setHeader("Cache-Control", "no-store");
                            if (exception instanceof org.springframework.security.web.csrf.CsrfException) {
                                response.getWriter().write("{\"code\":\"CSRF_INVALID\",\"message\":\"Phiên xác minh yêu cầu không hợp lệ. Vui lòng thử lại.\"}");
                                return;
                            }
                            response.getWriter().write("{\"message\":\"Bạn không có quyền thực hiện thao tác này\"}");
                        }))
                .authorizeHttpRequests(auth -> auth
                        .requestMatchers("/api/auth/login", "/api/auth/register", "/api/auth/csrf", "/api/auth/logout", "/error").permitAll()
                        .requestMatchers(HttpMethod.GET, "/api/health/live", "/api/health/ready").permitAll()
                        .requestMatchers(HttpMethod.HEAD, "/api/health/live", "/api/health/ready").permitAll()
                        .requestMatchers("/api/admin/**").hasRole("ADMIN")
                        .requestMatchers("/api/user/**").hasAnyRole("USER", "ADMIN")
                        .requestMatchers("/api/san-pham/my-posts", "/api/san-pham/my-posts/**").authenticated()
                        .requestMatchers(HttpMethod.GET, "/api/san-pham/**").permitAll()
                        .requestMatchers(HttpMethod.POST, "/api/san-pham/**").authenticated()
                        .requestMatchers(HttpMethod.PUT, "/api/san-pham/**").authenticated()
                        .requestMatchers(HttpMethod.DELETE, "/api/san-pham/**").authenticated()
                        .requestMatchers("/api/danh-muc/**").permitAll()
                        .anyRequest().authenticated()
                )
                .sessionManagement(session ->
                        session.sessionCreationPolicy(SessionCreationPolicy.STATELESS)
                )
                .addFilterBefore(
                        new SessionAuthenticationFilter(sessions, cookieSecure),
                        UsernamePasswordAuthenticationFilter.class
                )
                .addFilterBefore(new AuthRateLimitFilter(loginLimit, registerLimit, windowSeconds,
                        maxEntries, System::nanoTime), SessionAuthenticationFilter.class)
                .build();
    }

    static List<String> parseAllowedOrigins(String configured) {
        if (configured.isBlank()) return List.of();
        return Arrays.stream(configured.split(",", -1)).map(String::trim).map(origin -> {
            try {
                URI uri = URI.create(origin);
                if (origin.contains("*") || uri.getHost() == null
                        || !("https".equals(uri.getScheme()) || "http".equals(uri.getScheme()))
                        || uri.getUserInfo() != null || uri.getRawQuery() != null || uri.getRawFragment() != null
                        || (uri.getRawPath() != null && !uri.getRawPath().isEmpty()) || uri.getPort() > 65535) {
                    throw new IllegalArgumentException();
                }
                return origin;
            } catch (IllegalArgumentException exception) {
                throw new IllegalArgumentException("CORS_ALLOWED_ORIGINS must contain exact HTTP(S) origins without paths or wildcards");
            }
        }).distinct().toList();
    }

    @Bean
    public PasswordEncoder passwordEncoder() {
        return new BCryptPasswordEncoder();
    }
}
