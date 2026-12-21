package com.campus.share.service;

import com.campus.share.config.GlobalExceptionHandler;
import com.campus.share.controller.AuthController;
import com.campus.share.dto.LoginRequest;
import com.campus.share.entity.NguoiDung;
import com.campus.share.repository.NguoiDungRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.http.MediaType;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;
import org.springframework.web.server.ResponseStatusException;

import java.util.Optional;
import static org.assertj.core.api.Assertions.*;
import static org.mockito.Mockito.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

class AuthServiceTest {
    private final NguoiDungRepository users = mock(NguoiDungRepository.class);
    private final PasswordEncoder encoder = mock(PasswordEncoder.class);
    private final AuthSessionService sessions = mock(AuthSessionService.class);
    private AuthService service;
    private MockMvc mvc;

    @BeforeEach void setUp() {
        when(encoder.encode(anyString())).thenReturn("dummy-password-hash");
        when(sessions.create(any())).thenReturn(new AuthSessionService.Issued("s".repeat(43), java.time.Instant.now().plusSeconds(3600)));
        service = new AuthService(users, encoder, sessions);
        mvc = MockMvcBuilders.standaloneSetup(new AuthController(service, sessions, true))
                .setControllerAdvice(new GlobalExceptionHandler()).build();
    }

    private NguoiDung account() {
        var user = new NguoiDung();
        user.setId(7L); user.setTaiKhoan("known"); user.setMatKhau("existing-password-hash");
        user.setRole("USER"); user.setTenNguoiDung("Test user");
        return user;
    }

    @Test void invalidRegistrationDoesNotReachPersistence() throws Exception {
        String valid = """
                {"taiKhoan":"student","matKhau":"sample-password","tenNguoiDung":"Student",
                 "sdt":"0900000000","email":"student@example.org"}
                """;
        for (String candidate : java.util.List.of(
                valid.replace("student@example.org", "a".repeat(25) + "@example.org"),
                valid.replace("0900000000", "+++++++++"),
                valid.replace("Student", "x".repeat(256)),
                valid.replace("sample-password", "ế".repeat(25)))) {
            mvc.perform(post("/api/auth/register").contentType(MediaType.APPLICATION_JSON).content(candidate))
                    .andExpect(status().isBadRequest());
        }
        verifyNoInteractions(users);
    }

    @Test void absentAndIncorrectAccountsHaveTheSameHttpResponse() throws Exception {
        when(users.findByTaiKhoan("absent")).thenReturn(Optional.empty());
        when(users.findByTaiKhoan("known")).thenReturn(Optional.of(account()));
        var absent = mvc.perform(post("/api/auth/login").contentType(MediaType.APPLICATION_JSON)
                        .content("{\"taiKhoan\":\"absent\",\"matKhau\":\"wrong\"}"))
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.message").value("Thông tin đăng nhập không chính xác"))
                .andReturn().getResponse().getContentAsString();
        var wrong = mvc.perform(post("/api/auth/login").contentType(MediaType.APPLICATION_JSON)
                        .content("{\"taiKhoan\":\"known\",\"matKhau\":\"wrong\"}"))
                .andExpect(status().isUnauthorized()).andReturn().getResponse().getContentAsString();
        assertThat(wrong).isEqualTo(absent);
        verify(encoder).matches("wrong", "dummy-password-hash");
        verify(encoder).matches("wrong", "existing-password-hash");
    }

    @Test void successfulLoginUsesSecureHttpOnlyCookieAndNeverReturnsTheSecretInJson() throws Exception {
        when(users.findByTaiKhoan("known")).thenReturn(Optional.of(account()));
        when(encoder.matches("correct", "existing-password-hash")).thenReturn(true);
        mvc.perform(post("/api/auth/login").contentType(MediaType.APPLICATION_JSON)
                        .content("{\"taiKhoan\":\"known\",\"matKhau\":\"correct\"}"))
                .andExpect(status().isOk()).andExpect(jsonPath("$.role").value("USER"))
                .andExpect(jsonPath("$.id").value(7)).andExpect(jsonPath("$.token").doesNotExist())
                .andExpect(header().string("Cache-Control", "no-store"))
                .andExpect(header().string("Set-Cookie", org.hamcrest.Matchers.allOf(
                        org.hamcrest.Matchers.startsWith("__Host-CAMPUS_SESSION="),
                        org.hamcrest.Matchers.containsString("Path=/;"),
                        org.hamcrest.Matchers.containsString("HttpOnly"), org.hamcrest.Matchers.containsString("Secure"),
                        org.hamcrest.Matchers.containsString("SameSite=Lax"))));
    }

    @Test void evenADummyHashMatchCannotAuthenticateANonexistentAccount() {
        when(users.findByTaiKhoan("absent")).thenReturn(Optional.empty());
        when(encoder.matches("correct", "dummy-password-hash")).thenReturn(true);
        var request = new LoginRequest(); request.setTaiKhoan("absent"); request.setMatKhau("correct");
        assertThatThrownBy(() -> service.login(request)).isInstanceOf(ResponseStatusException.class)
                .hasMessageContaining("401");
    }
}
