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

    public NguoiDung getCurrentUserProfile() {
        Authentication authentication = SecurityContextHolder.getContext().getAuthentication();
        if (authentication == null || !authentication.isAuthenticated()) {
            throw new ResponseStatusException(HttpStatus.UNAUTHORIZED, "Chưa đăng nhập");
        }
        String taiKhoan = authentication.getName();
        NguoiDung user = nguoiDungRepository.findByTaiKhoan(taiKhoan)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Không tìm thấy người dùng"));

        user.setMatKhau(null);
        return user;
    }

    public NguoiDung updateProfile(NguoiDung request) {
        Authentication authentication = SecurityContextHolder.getContext().getAuthentication();
        if (authentication == null || !authentication.isAuthenticated()) {
            throw new ResponseStatusException(HttpStatus.UNAUTHORIZED, "Chưa đăng nhập");
        }
        String taiKhoan = authentication.getName();
        NguoiDung user = nguoiDungRepository.findByTaiKhoan(taiKhoan)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Không tìm thấy người dùng"));

        user.setTenNguoiDung(request.getTenNguoiDung());
        user.setSdt(request.getSdt());
        user.setEmail(request.getEmail());

        nguoiDungRepository.save(user);
        user.setMatKhau(null);
        return user;
    }
}
