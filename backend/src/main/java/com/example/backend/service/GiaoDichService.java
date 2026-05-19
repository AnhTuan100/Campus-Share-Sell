package com.example.backend.service;

import com.example.backend.entity.GiaoDich;
import com.example.backend.entity.NguoiDung;
import com.example.backend.entity.SanPham;
import com.example.backend.repository.GiaoDichRepository;
import com.example.backend.repository.NguoiDungRepository;
import com.example.backend.repository.SanPhamRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Service;
import org.springframework.web.server.ResponseStatusException;

import java.math.BigDecimal;
import java.time.LocalDate;

@Service
@RequiredArgsConstructor
public class GiaoDichService {

    private final GiaoDichRepository giaoDichRepository;
    private final SanPhamRepository sanPhamRepository;
    private final NguoiDungRepository nguoiDungRepository;

    public GiaoDich taoGiaoDich(Long sanPhamId) {
        Authentication authentication = SecurityContextHolder.getContext().getAuthentication();
        if (authentication == null || !authentication.isAuthenticated()) {
            throw new ResponseStatusException(HttpStatus.UNAUTHORIZED, "Chưa đăng nhập");
        }
        
        NguoiDung nguoiMua = nguoiDungRepository.findByTaiKhoan(authentication.getName())
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.UNAUTHORIZED, "Không tìm thấy người dùng"));

        SanPham sanPham = sanPhamRepository.findById(sanPhamId)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Không tìm thấy sản phẩm"));

        if (!"AVAILABLE".equals(sanPham.getTrangThai())) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Sản phẩm này không còn sẵn sàng (đã được thuê/mua)");
        }
        
        if (sanPham.getNguoiDung() != null && sanPham.getNguoiDung().getId().equals(nguoiMua.getId())) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Bạn không thể tự mua/thuê sản phẩm của chính mình");
        }

        sanPham.setTrangThai("RENTED");
        sanPhamRepository.save(sanPham);

        GiaoDich giaoDich = new GiaoDich();
        giaoDich.setSanPham(sanPham);
        giaoDich.setNguoiMua(nguoiMua);
        giaoDich.setNgayBatDau(LocalDate.now());
        
        if ("RENT".equals(sanPham.getLoai())) {
            giaoDich.setNgayKetThuc(LocalDate.now().plusDays(7));
        }

        giaoDich.setTongTien(sanPham.getGia());
        giaoDich.setTrangThaiThanhToan("CHUA_THANH_TOAN");

        return giaoDichRepository.save(giaoDich);
    }
}
