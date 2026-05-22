package com.example.backend.service;

import com.example.backend.entity.NguoiDung;
import com.example.backend.model.LoginRequest;
import com.example.backend.model.LoginResponse;
import com.example.backend.model.RegisterRequest;
import com.example.backend.repository.NguoiDungRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.web.server.ResponseStatusException;

@Service
@RequiredArgsConstructor
public class AuthService {
    private final NguoiDungRepository nguoiDungRepository;
    private final PasswordEncoder passwordEncoder;
    private final JwtService jwtService;

    public LoginResponse login(LoginRequest request) {
        NguoiDung nguoiDung = nguoiDungRepository.findByTaiKhoan(request.getTaiKhoan())
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.UNAUTHORIZED,
                        "Tài khoản không tồn tại"
                ));

        boolean isPasswordCorrect = passwordEncoder.matches(
                request.getMatKhau(),
                nguoiDung.getMatKhau()
        );

        if (!isPasswordCorrect) {
            throw new ResponseStatusException(
                    HttpStatus.UNAUTHORIZED,
                    "Mật khẩu không đúng"
            );
        }

        String token = jwtService.generateToken(nguoiDung);

        return new LoginResponse(
                token,
                nguoiDung.getRole(),
                nguoiDung.getId(),
                nguoiDung.getTaiKhoan(),
                nguoiDung.getTenNguoiDung()
        );
    }

    public void register(RegisterRequest request) {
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
