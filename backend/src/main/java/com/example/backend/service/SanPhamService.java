package com.example.backend.service;

import com.example.backend.entity.NguoiDung;
import com.example.backend.entity.SanPham;
import com.example.backend.repository.NguoiDungRepository;
import com.example.backend.repository.SanPhamRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.security.core.Authentication;
import org.springframework.security.authentication.AnonymousAuthenticationToken;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.web.server.ResponseStatusException;
import org.springframework.http.HttpStatus;

import java.util.List;

@Service
@RequiredArgsConstructor
public class SanPhamService {

    private final SanPhamRepository sanPhamRepository;
    private final NguoiDungRepository nguoiDungRepository;

    public List<SanPham> getAllSanPham() {
        return sanPhamRepository.findAll();
    }

    public SanPham themSanPham(SanPham sanPham) {
        NguoiDung nguoiDungHienTai = getNguoiDungHienTai();
        
        sanPham.setId(null);
        sanPham.setNguoiDung(nguoiDungHienTai);
        
        return sanPhamRepository.save(sanPham);
    }

    public SanPham capNhatSanPham(Long id, SanPham sanPhamMoi) {
        NguoiDung nguoiDungHienTai = getNguoiDungHienTai();

        SanPham sanPhamCu = sanPhamRepository.findById(id)
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.NOT_FOUND,
                        "Không tìm thấy sản phẩm"
                ));

        if (!coQuyenSuaXoa(nguoiDungHienTai, sanPhamCu)) {
            throw new ResponseStatusException(
                    HttpStatus.FORBIDDEN,
                    "Bạn không có quyền sửa bài đăng này"
            );
        }

        sanPhamCu.setTieuDe(sanPhamMoi.getTieuDe());
        sanPhamCu.setMoTa(sanPhamMoi.getMoTa());
        sanPhamCu.setGia(sanPhamMoi.getGia());
        sanPhamCu.setLoai(sanPhamMoi.getLoai());
        sanPhamCu.setTrangThai(sanPhamMoi.getTrangThai());
        sanPhamCu.setDanhMuc(sanPhamMoi.getDanhMuc());
        sanPhamCu.setHinhAnh(sanPhamMoi.getHinhAnh());

        return sanPhamRepository.save(sanPhamCu);
    }

    public void xoaSanPham(Long id) {
        NguoiDung nguoiDungHienTai = getNguoiDungHienTai();

        SanPham sanPham = sanPhamRepository.findById(id)
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.NOT_FOUND,
                        "Không tìm thấy sản phẩm"
                ));

        if (!coQuyenSuaXoa(nguoiDungHienTai, sanPham)) {
            throw new ResponseStatusException(
                    HttpStatus.FORBIDDEN,
                    "Bạn không có quyền xoá bài đăng này"
            );
        }

        sanPhamRepository.delete(sanPham);
    }

    public List<SanPham> getByDanhMuc(Long id) {
        return sanPhamRepository.findByDanhMucId(id);
    }

    public SanPham getById(Long id) {
    return sanPhamRepository.findById(id)
            .orElseThrow(() -> new ResponseStatusException(
                    HttpStatus.NOT_FOUND,
                    "Không tìm thấy sản phẩm"
            ));
}

    public List<SanPham> searchSanPham(String keyword) {
        return sanPhamRepository.findByTieuDeContainingIgnoreCase(keyword);
    }

    public List<SanPham> getMyPosts() {
        NguoiDung nguoiDungHienTai = getNguoiDungHienTai();
        return sanPhamRepository.findByNguoiDungIdOrderByIdDesc(nguoiDungHienTai.getId());
    }

    private NguoiDung getNguoiDungHienTai() {
        Authentication authentication = SecurityContextHolder.getContext().getAuthentication();

        if (authentication == null
                || !authentication.isAuthenticated()
                || authentication instanceof AnonymousAuthenticationToken) {
            throw new ResponseStatusException(HttpStatus.UNAUTHORIZED, "Bạn chưa đăng nhập");
        }

        String taiKhoan = authentication.getName();

        return nguoiDungRepository.findByTaiKhoan(taiKhoan)
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.UNAUTHORIZED,
                        "Không xác thực được người dùng"
                ));
    }

    private boolean coQuyenSuaXoa(NguoiDung nguoiDungHienTai, SanPham sanPham) {
        if ("ADMIN".equalsIgnoreCase(nguoiDungHienTai.getRole())) {
            return true;
        }

        return sanPham.getNguoiDung() != null
                && sanPham.getNguoiDung().getId() != null
                && sanPham.getNguoiDung().getId().equals(nguoiDungHienTai.getId());
    }
}
