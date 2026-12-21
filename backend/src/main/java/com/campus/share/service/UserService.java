package com.campus.share.service;

import com.campus.share.entity.NguoiDung;
import com.campus.share.repository.NguoiDungRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Service;
import org.springframework.web.server.ResponseStatusException;

import java.util.regex.Pattern;

@Service
@RequiredArgsConstructor
public class UserService {
    private final NguoiDungRepository nguoiDungRepository;

    private static final Pattern EMAIL_PATTERN = Pattern.compile("^[^@\\s]+@[^@\\s]+\\.[^@\\s]+$");
    private static final Pattern PHONE_PATTERN = Pattern.compile("^[+]?[0-9]{9,15}$");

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

        if (request == null) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Dữ liệu cập nhật không hợp lệ");
        }

        String tenNguoiDung = request.getTenNguoiDung() != null ? request.getTenNguoiDung().trim() : "";
        String email = request.getEmail() != null ? request.getEmail().trim() : "";
        String sdt = request.getSdt() != null ? request.getSdt().trim() : "";

        if (tenNguoiDung.length() > 255 || email.length() > 30) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Họ tên tối đa 255 ký tự và email tối đa 30 ký tự");
        }
        if (tenNguoiDung.isBlank()) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Tên người dùng không được để trống");
        }
        if (email.isBlank()) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Email không được để trống");
        }
        if (!EMAIL_PATTERN.matcher(email).matches()) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Email không hợp lệ");
        }
        if (sdt.isBlank()) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Số điện thoại không được để trống");
        }
        if (!PHONE_PATTERN.matcher(sdt).matches()) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Số điện thoại không hợp lệ");
        }

        String emailHienTai = user.getEmail();
        boolean emailThayDoi = emailHienTai == null
                || !emailHienTai.equalsIgnoreCase(email);
        if (emailThayDoi && nguoiDungRepository.existsByEmail(email)) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Email đã được sử dụng bởi tài khoản khác");
        }

        user.setTenNguoiDung(tenNguoiDung);
        user.setSdt(sdt);
        user.setEmail(email);

        nguoiDungRepository.save(user);
        user.setMatKhau(null);
        return user;
    }
}
