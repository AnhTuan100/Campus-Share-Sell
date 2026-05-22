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
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import java.time.LocalDate;
import java.util.List;

@Service
@RequiredArgsConstructor
public class GiaoDichService {

    private final GiaoDichRepository giaoDichRepository;
    private final SanPhamRepository sanPhamRepository;
    private final NguoiDungRepository nguoiDungRepository;

    @Transactional
    public GiaoDich taoGiaoDich(Long sanPhamId) {
        NguoiDung nguoiMua = getNguoiDungHienTai();

        SanPham sanPham = sanPhamRepository.findById(sanPhamId)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Không tìm thấy sản phẩm"));

        if (!"AVAILABLE".equals(sanPham.getTrangThai())) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Sản phẩm này không còn sẵn sàng (đã được thuê/mua)");
        }

        if (sanPham.getNguoiDung() != null && sanPham.getNguoiDung().getId().equals(nguoiMua.getId())) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Bạn không thể tự mua/thuê sản phẩm của chính mình");
        }

        if ("RENT".equals(sanPham.getLoai())) {
            sanPham.setTrangThai("RENTED");
        } else {
            sanPham.setTrangThai("SOLD");
        }
        sanPhamRepository.save(sanPham);

        GiaoDich giaoDich = new GiaoDich();
        giaoDich.setSanPham(sanPham);
        giaoDich.setNguoiMua(nguoiMua);
        giaoDich.setNgayBatDau(LocalDate.now());
        giaoDich.setTrangThai("DANG_THUE");

        if ("RENT".equals(sanPham.getLoai())) {
            giaoDich.setNgayKetThuc(LocalDate.now().plusDays(7));
        }

        giaoDich.setTongTien(sanPham.getGia());
        giaoDich.setTrangThaiThanhToan("CHUA_THANH_TOAN");

        return giaoDichRepository.save(giaoDich);
    }

    public List<GiaoDich> layGiaoDichCuaToi() {
        NguoiDung nguoiMua = getNguoiDungHienTai();
        return giaoDichRepository.findByNguoiMuaIdOrderByIdDesc(nguoiMua.getId());
    }

    public List<GiaoDich> layGiaoDichBanRa() {
        NguoiDung nguoiBan = getNguoiDungHienTai();
        return giaoDichRepository.findBySanPham_NguoiDung_IdOrderByIdDesc(nguoiBan.getId());
    }

    @Transactional
    public GiaoDich ketThucGiaoDich(Long giaoDichId) {
        NguoiDung nguoiDung = getNguoiDungHienTai();

        GiaoDich giaoDich = giaoDichRepository.findById(giaoDichId)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Không tìm thấy giao dịch"));

        String trangThaiGd = giaoDich.getTrangThai() != null ? giaoDich.getTrangThai() : "DANG_THUE";
        if ("HOAN_THANH".equals(trangThaiGd)) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Giao dịch đã được kết thúc trước đó");
        }

        SanPham sanPham = giaoDich.getSanPham();
        if (sanPham == null) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Giao dịch không hợp lệ");
        }

        boolean laNguoiMua = giaoDich.getNguoiMua() != null
                && giaoDich.getNguoiMua().getId().equals(nguoiDung.getId());
        boolean laNguoiBan = sanPham.getNguoiDung() != null
                && sanPham.getNguoiDung().getId().equals(nguoiDung.getId());

        if (!laNguoiMua && !laNguoiBan) {
            throw new ResponseStatusException(HttpStatus.FORBIDDEN, "Bạn không có quyền kết thúc giao dịch này");
        }

        if (!"RENT".equals(sanPham.getLoai())) {
            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "Chỉ giao dịch thuê (RENT) mới có thể kết thúc và trả đồ"
            );
        }

        sanPham.setTrangThai("AVAILABLE");
        sanPhamRepository.save(sanPham);

        giaoDich.setTrangThai("HOAN_THANH");
        giaoDich.setNgayKetThuc(LocalDate.now());

        return giaoDichRepository.save(giaoDich);
    }

    private NguoiDung getNguoiDungHienTai() {
        Authentication authentication = SecurityContextHolder.getContext().getAuthentication();
        if (authentication == null || !authentication.isAuthenticated()) {
            throw new ResponseStatusException(HttpStatus.UNAUTHORIZED, "Chưa đăng nhập");
        }

        return nguoiDungRepository.findByTaiKhoan(authentication.getName())
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.UNAUTHORIZED, "Không tìm thấy người dùng"));
    }
}
