package com.campus.share.service;

import com.campus.share.entity.NguoiDung;
import com.campus.share.entity.SanPham;
import com.campus.share.repository.GiaoDichRepository;
import com.campus.share.repository.SanPhamRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.web.server.ResponseStatusException;
import org.springframework.http.HttpStatus;

import java.util.List;

@Service
@RequiredArgsConstructor
public class SanPhamService {

    public static final String LOAI_RENT = "RENT";
    public static final String TRANG_THAI_AVAILABLE = "AVAILABLE";
    public static final String TRANG_THAI_RENTED = "RENTED";
    public static final String TRANG_THAI_SOLD = "SOLD";

    private final SanPhamRepository sanPhamRepository;
    private final GiaoDichRepository giaoDichRepository;
    private final GiaoDichService giaoDichService;
    private final UserService userService;

    public List<SanPham> getAllSanPham() {
        return sanPhamRepository.findAll();
    }

    public SanPham themSanPham(SanPham sanPham) {
        NguoiDung nguoiDungHienTai = userService.getAuthenticatedUser();
        
        sanPham.setId(null);
        sanPham.setNguoiDung(nguoiDungHienTai);
        sanPham.setTrangThai(TRANG_THAI_AVAILABLE);
        
        return sanPhamRepository.save(sanPham);
    }

    public SanPham capNhatSanPham(Long id, SanPham sanPhamMoi) {
        NguoiDung nguoiDungHienTai = userService.getAuthenticatedUser();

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

        boolean dangDuocThue = giaoDichRepository.existsBySanPham_IdAndTrangThai(
                id,
                GiaoDichService.TRANG_THAI_DANG_THUE
        );

        if (dangDuocThue) {
            if (TRANG_THAI_AVAILABLE.equals(sanPhamMoi.getTrangThai())) {
                if (!LOAI_RENT.equals(sanPhamCu.getLoai())) {
                    throw new ResponseStatusException(
                            HttpStatus.BAD_REQUEST,
                            "Chỉ sản phẩm cho thuê mới có thể xác nhận trả đồ"
                    );
                }
                giaoDichService.ketThucThueTheoSanPham(id);
                sanPhamCu = sanPhamRepository.findById(id)
                        .orElseThrow(() -> new ResponseStatusException(
                                HttpStatus.NOT_FOUND,
                                "Không tìm thấy sản phẩm"
                        ));
            } else {
                sanPhamCu.setTieuDe(sanPhamMoi.getTieuDe());
                sanPhamCu.setMoTa(sanPhamMoi.getMoTa());
                sanPhamCu.setHinhAnh(sanPhamMoi.getHinhAnh());
                return sanPhamRepository.save(sanPhamCu);
            }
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
        NguoiDung nguoiDungHienTai = userService.getAuthenticatedUser();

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

        if (giaoDichRepository.existsBySanPham_IdAndTrangThai(
                id, GiaoDichService.TRANG_THAI_DANG_THUE)) {
            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "Sản phẩm đang được thuê, không thể xóa"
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
        if (keyword == null || keyword.isBlank()) {
            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "Từ khóa tìm kiếm không được để trống"
            );
        }
        return sanPhamRepository.findByTieuDeContainingIgnoreCase(keyword.trim());
    }

    public List<SanPham> getMyPosts() {
        NguoiDung nguoiDungHienTai = userService.getAuthenticatedUser();
        return sanPhamRepository.findByNguoiDungIdOrderByIdDesc(nguoiDungHienTai.getId());
    }

    private boolean coQuyenSuaXoa(NguoiDung nguoiDungHienTai, SanPham sanPham) {
        if (NguoiDung.ROLE_ADMIN.equalsIgnoreCase(nguoiDungHienTai.getRole())) {
            return true;
        }

        return sanPham.getNguoiDung() != null
                && sanPham.getNguoiDung().getId() != null
                && sanPham.getNguoiDung().getId().equals(nguoiDungHienTai.getId());
    }
}
