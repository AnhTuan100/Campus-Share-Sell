package com.campus.share.service;

import com.campus.share.entity.NguoiDung;
import com.campus.share.dto.LoginRequest;
import com.campus.share.dto.LoginResponse;
import com.campus.share.dto.RegisterRequest;
import com.campus.share.repository.NguoiDungRepository;
import org.springframework.http.HttpStatus;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.web.server.ResponseStatusException;
import java.util.UUID;

@Service
public class AuthService {
    private final NguoiDungRepository nguoiDungRepository;
    private final PasswordEncoder passwordEncoder;
    private final AuthSessionService sessions;
    private final String dummyPasswordHash;

    public AuthService(NguoiDungRepository nguoiDungRepository, PasswordEncoder passwordEncoder,
                       AuthSessionService sessions) {
        this.nguoiDungRepository = nguoiDungRepository;
        this.passwordEncoder = passwordEncoder;
        this.sessions = sessions;
        // Also perform password verification when an account does not exist.
        this.dummyPasswordHash = passwordEncoder.encode(UUID.randomUUID().toString());
    }

    public LoginResponse login(LoginRequest request) {
        var account = nguoiDungRepository.findByTaiKhoan(request.getTaiKhoan());
        boolean isPasswordCorrect = passwordEncoder.matches(
                request.getMatKhau(),
                account.map(NguoiDung::getMatKhau).orElse(dummyPasswordHash)
        );

        if (account.isEmpty() || !isPasswordCorrect) {
            throw new ResponseStatusException(
                    HttpStatus.UNAUTHORIZED,
                    "Thông tin đăng nhập không chính xác"
            );
        }

        NguoiDung nguoiDung = account.orElseThrow();
        var session = sessions.create(nguoiDung);

        return new LoginResponse(
                session.secret(),
                nguoiDung.getRole(),
                nguoiDung.getId(),
                nguoiDung.getTaiKhoan(),
                nguoiDung.getTenNguoiDung(),
                session.expiresAt().toEpochMilli()
        );
    }

    public void register(RegisterRequest request) {
        if (request.getMatKhau().getBytes(java.nio.charset.StandardCharsets.UTF_8).length > 72) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Mật khẩu vượt quá 72 byte UTF-8");
        }
        if (nguoiDungRepository.existsByTaiKhoan(request.getTaiKhoan())) {
            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "Tài khoản đã tồn tại"
            );
        }

        if (nguoiDungRepository.existsByEmail(request.getEmail())) {
            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "Email đã được sử dụng"
            );
        }

        NguoiDung newUser = new NguoiDung();
        newUser.setTaiKhoan(request.getTaiKhoan());
        newUser.setMatKhau(passwordEncoder.encode(request.getMatKhau()));
        newUser.setTenNguoiDung(request.getTenNguoiDung());
        newUser.setSdt(request.getSdt());
        newUser.setEmail(request.getEmail());
        newUser.setRole(NguoiDung.ROLE_USER);

        nguoiDungRepository.save(newUser);
    }
}
