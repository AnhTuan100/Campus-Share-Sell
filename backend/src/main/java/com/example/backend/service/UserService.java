package com.example.backend.service;

import com.example.backend.entity.NguoiDung;
import com.example.backend.repository.NguoiDungRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Service;
import org.springframework.web.server.ResponseStatusException;

@Service
@RequiredArgsConstructor
public class UserService {
    private final NguoiDungRepository nguoiDungRepository;

    public NguoiDung getAuthenticatedUser() {
        Authentication authentication = SecurityContextHolder.getContext().getAuthentication();
        if (authentication == null || !authentication.isAuthenticated() || "anonymousUser".equals(authentication.getName())) {
            throw new ResponseStatusException(HttpStatus.UNAUTHORIZED, "Chưa đăng nhập");
        }
        String taiKhoan = authentication.getName();
        return nguoiDungRepository.findByTaiKhoan(taiKhoan)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Không tìm thấy người dùng"));
    }

    public NguoiDung getCurrentUserProfile() {
        NguoiDung user = getAuthenticatedUser();
        user.setMatKhau(null);
        return user;
    }

    public NguoiDung updateProfile(NguoiDung request) {
        NguoiDung user = getAuthenticatedUser();

        if (request.getTenNguoiDung() == null || request.getTenNguoiDung().isBlank()) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Tên người dùng không được để trống");
        }
        if (request.getEmail() == null || request.getEmail().isBlank()) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Email không được để trống");
        }
        if (request.getSdt() == null || request.getSdt().isBlank()) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Số điện thoại không được để trống");
        }

        String emailHienTai = user.getEmail();
        boolean emailThayDoi = emailHienTai == null
                || !emailHienTai.equalsIgnoreCase(request.getEmail());
        if (emailThayDoi && nguoiDungRepository.existsByEmail(request.getEmail())) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Email đã được sử dụng bởi tài khoản khác");
        }

        user.setTenNguoiDung(request.getTenNguoiDung());
        user.setSdt(request.getSdt());
        user.setEmail(request.getEmail());

        nguoiDungRepository.save(user);
        user.setMatKhau(null);
        return user;
    }
}
