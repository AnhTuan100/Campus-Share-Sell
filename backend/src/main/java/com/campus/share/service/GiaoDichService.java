package com.campus.share.service;

import com.campus.share.entity.GiaoDich;
import com.campus.share.entity.NguoiDung;
import com.campus.share.entity.SanPham;
import com.campus.share.repository.GiaoDichRepository;
import com.campus.share.repository.SanPhamRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import java.time.LocalDate;
import java.util.List;

@Service
@RequiredArgsConstructor
public class GiaoDichService {

    public static final String TRANG_THAI_DANG_THUE = "DANG_THUE";
    public static final String TRANG_THAI_HOAN_THANH = "HOAN_THANH";
    public static final String TRANG_THAI_CHUA_THANH_TOAN = "CHUA_THANH_TOAN";

    private final GiaoDichRepository giaoDichRepository;
    private final SanPhamRepository sanPhamRepository;
    private final UserService userService;

    @Transactional
    public GiaoDich taoGiaoDich(Long sanPhamId) {
        NguoiDung nguoiMua = userService.getAuthenticatedUser();

        SanPham sanPham = sanPhamRepository.findByIdForUpdate(sanPhamId)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Không tìm thấy sản phẩm"));

        if (!SanPhamService.TRANG_THAI_AVAILABLE.equals(sanPham.getTrangThai())) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Sản phẩm này không còn sẵn sàng (đã được thuê/mua)");
        }

        if (sanPham.getNguoiDung() != null && sanPham.getNguoiDung().getId().equals(nguoiMua.getId())) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Bạn không thể tự mua/thuê sản phẩm của chính mình");
        }

        if (SanPhamService.LOAI_RENT.equals(sanPham.getLoai())) {
            sanPham.setTrangThai(SanPhamService.TRANG_THAI_RENTED);
        } else {
            sanPham.setTrangThai(SanPhamService.TRANG_THAI_SOLD);
        }
        sanPhamRepository.save(sanPham);

        GiaoDich giaoDich = new GiaoDich();
        giaoDich.setSanPham(sanPham);
        giaoDich.setNguoiMua(nguoiMua);
        giaoDich.setNgayBatDau(LocalDate.now());

        if (SanPhamService.LOAI_RENT.equals(sanPham.getLoai())) {
            giaoDich.setTrangThai(TRANG_THAI_DANG_THUE);
            giaoDich.setNgayKetThuc(LocalDate.now().plusDays(7));
        } else {
            giaoDich.setTrangThai(TRANG_THAI_HOAN_THANH);
            giaoDich.setNgayKetThuc(LocalDate.now());
        }

        giaoDich.setTongTien(sanPham.getGia());
        giaoDich.setTrangThaiThanhToan(TRANG_THAI_CHUA_THANH_TOAN);

        return giaoDichRepository.save(giaoDich);
    }

    public List<GiaoDich> layGiaoDichCuaToi() {
        NguoiDung nguoiMua = userService.getAuthenticatedUser();
        return giaoDichRepository.findByNguoiMuaIdOrderByIdDesc(nguoiMua.getId());
    }

    public List<GiaoDich> layGiaoDichBanRa() {
        NguoiDung nguoiBan = userService.getAuthenticatedUser();
        return giaoDichRepository.findBySanPham_NguoiDung_IdOrderByIdDesc(nguoiBan.getId());
    }

    @Transactional
    public GiaoDich ketThucThueTheoSanPham(Long sanPhamId) {
        GiaoDich giaoDich = giaoDichRepository
                .findFirstBySanPham_IdAndTrangThaiOrderByIdDesc(sanPhamId, TRANG_THAI_DANG_THUE)
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.BAD_REQUEST,
                        "Không có giao dịch thuê đang hoạt động cho sản phẩm này"
                ));
        return ketThucGiaoDich(giaoDich.getId());
    }

    @Transactional
    public GiaoDich ketThucGiaoDich(Long giaoDichId) {
        NguoiDung nguoiDung = userService.getAuthenticatedUser();

        GiaoDich giaoDich = giaoDichRepository.findById(giaoDichId)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Không tìm thấy giao dịch"));

        String trangThaiGd = giaoDich.getTrangThai() != null ? giaoDich.getTrangThai() : TRANG_THAI_DANG_THUE;
        if (TRANG_THAI_HOAN_THANH.equals(trangThaiGd)) {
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

        if (!SanPhamService.LOAI_RENT.equals(sanPham.getLoai())) {
            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "Chỉ giao dịch thuê (RENT) mới có thể kết thúc và trả đồ"
            );
        }

        sanPham.setTrangThai(SanPhamService.TRANG_THAI_AVAILABLE);
        sanPhamRepository.save(sanPham);

        giaoDich.setTrangThai(TRANG_THAI_HOAN_THANH);
        giaoDich.setNgayKetThuc(LocalDate.now());

        return giaoDichRepository.save(giaoDich);
    }
}
