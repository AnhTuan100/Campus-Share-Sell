package com.campus.share.service;

import com.campus.share.entity.NguoiDung;
import com.campus.share.entity.SanPham;
import com.campus.share.dto.SanPhamPageResponse;
import com.campus.share.repository.GiaoDichRepository;
import com.campus.share.repository.SanPhamRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.multipart.MultipartFile;
import org.springframework.web.server.ResponseStatusException;
import org.springframework.http.HttpStatus;

import java.math.BigDecimal;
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
    private final CloudinaryService cloudinaryService;

    public List<SanPham> getAllSanPham() {
        return sanPhamRepository.findByTrangThaiOrderByIdDesc(TRANG_THAI_AVAILABLE);
    }

    @Transactional(readOnly = true)
    public SanPhamPageResponse getPage(int page, int size, String keyword) {
        Pageable pageable = productPageable(page, size);
        String search = keyword == null ? "" : keyword.trim();
        if (search.length() > 255) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Từ khóa tìm kiếm tối đa 255 ký tự");
        }
        Page<SanPham> result = search.isEmpty()
                ? sanPhamRepository.findByTrangThai(TRANG_THAI_AVAILABLE, pageable)
                : sanPhamRepository.findByTieuDeContainingIgnoreCaseAndTrangThai(search, TRANG_THAI_AVAILABLE, pageable);
        return SanPhamPageResponse.from(result);
    }

    @Transactional(readOnly = true)
    public SanPhamPageResponse getMyPostsPage(int page, int size) {
        NguoiDung user = userService.getAuthenticatedUser();
        Pageable pageable = productPageable(page, size);
        return SanPhamPageResponse.from(sanPhamRepository.findByNguoiDungId(user.getId(), pageable));
    }

    private Pageable productPageable(int page, int size) {
        if (page < 0 || size < 1 || size > 100) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Trang phải từ 0 và số sản phẩm mỗi trang từ 1 đến 100");
        }
        return PageRequest.of(page, size, Sort.by(Sort.Direction.DESC, "id"));
    }

    public SanPham themSanPham(SanPham sanPham) {
        NguoiDung nguoiDungHienTai = userService.getAuthenticatedUser();

        validateSanPhamPayload(sanPham, true, true);
        return luuSanPhamMoi(sanPham, nguoiDungHienTai);
    }

    public SanPham themSanPhamCoAnh(SanPham sanPham, MultipartFile anh) {
        NguoiDung nguoiDungHienTai = userService.getAuthenticatedUser();

        validateSanPhamPayload(sanPham, true, false);
        String anhUrl = cloudinaryService.uploadAnh(anh);
        sanPham.setHinhAnh(anhUrl);

        return luuSanPhamMoi(sanPham, nguoiDungHienTai);
    }

    private SanPham luuSanPhamMoi(SanPham sanPham, NguoiDung nguoiDungHienTai) {
        sanPham.setId(null);
        sanPham.setNguoiDung(nguoiDungHienTai);
        sanPham.setTrangThai(TRANG_THAI_AVAILABLE);
        
        return sanPhamRepository.save(sanPham);
    }

    public SanPham capNhatSanPhamCoAnh(Long id, SanPham sanPhamMoi, MultipartFile anh) {
        SanPham sanPhamCu = laySanPhamCoQuyenSua(id);
        validateSanPhamPayload(sanPhamMoi, false);

        if (anh != null && !anh.isEmpty()) {
            String anhUrl = cloudinaryService.uploadAnh(anh);
            sanPhamMoi.setHinhAnh(anhUrl);
        } else {
            sanPhamMoi.setHinhAnh(sanPhamCu.getHinhAnh());
        }

        return luuCapNhatSanPham(sanPhamCu, sanPhamMoi);
    }

    public SanPham capNhatSanPham(Long id, SanPham sanPhamMoi) {
        SanPham sanPhamCu = laySanPhamCoQuyenSua(id);
        validateSanPhamPayload(sanPhamMoi, false);
        return luuCapNhatSanPham(sanPhamCu, sanPhamMoi);
    }

    private SanPham laySanPhamCoQuyenSua(Long id) {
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

        return sanPhamCu;
    }

    private SanPham luuCapNhatSanPham(SanPham sanPhamCu, SanPham sanPhamMoi) {
        Long id = sanPhamCu.getId();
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

    @Transactional
    public void xoaSanPham(Long id) {
        NguoiDung nguoiDungHienTai = userService.getAuthenticatedUser();

        SanPham sanPham = sanPhamRepository.findByIdForUpdate(id)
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

        if (giaoDichRepository.existsBySanPham_Id(id)) {
            throw new ResponseStatusException(HttpStatus.CONFLICT,
                    "Không thể xóa sản phẩm đã có lịch sử giao dịch");
        }
        sanPhamRepository.delete(sanPham);
    }

    public List<SanPham> getByDanhMuc(Long id) {
        return sanPhamRepository.findByDanhMucIdAndTrangThaiOrderByIdDesc(id, TRANG_THAI_AVAILABLE);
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
        return sanPhamRepository.findByTieuDeContainingIgnoreCaseAndTrangThaiOrderByIdDesc(
                keyword.trim(),
                TRANG_THAI_AVAILABLE
        );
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

    private void validateSanPhamPayload(SanPham payload, boolean isCreate) {
        validateSanPhamPayload(payload, isCreate, true);
    }

    private void validateSanPhamPayload(SanPham payload, boolean isCreate, boolean yeuCauHinhAnh) {
        if (payload == null) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Dữ liệu sản phẩm không hợp lệ");
        }

        if (payload.getDanhMuc() == null || payload.getDanhMuc().getId() == null) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Vui lòng chọn danh mục sản phẩm");
        }

        String tieuDe = payload.getTieuDe() != null ? payload.getTieuDe().trim() : "";
        if (tieuDe.isBlank()) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Tiêu đề không được để trống");
        }
        payload.setTieuDe(tieuDe);

        BigDecimal gia = payload.getGia();
        if (gia == null || gia.compareTo(BigDecimal.ZERO) <= 0) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Giá phải lớn hơn 0");
        }

        String loai = payload.getLoai() != null ? payload.getLoai().trim().toUpperCase() : "";
        if (!(LOAI_RENT.equals(loai) || "SALE".equals(loai))) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Loại sản phẩm phải là RENT hoặc SALE");
        }
        payload.setLoai(loai);

        if (isCreate && yeuCauHinhAnh) {
            String hinhAnh = payload.getHinhAnh() != null ? payload.getHinhAnh().trim() : "";
            if (hinhAnh.isBlank()) {
                throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Vui lòng nhập URL hình ảnh");
            }
            payload.setHinhAnh(hinhAnh);
        } else if (payload.getHinhAnh() != null) {
            payload.setHinhAnh(payload.getHinhAnh().trim());
        }

        if (payload.getTrangThai() != null && !payload.getTrangThai().isBlank()) {
            String trangThai = payload.getTrangThai().trim().toUpperCase();
            boolean hopLe = TRANG_THAI_AVAILABLE.equals(trangThai)
                    || TRANG_THAI_RENTED.equals(trangThai)
                    || TRANG_THAI_SOLD.equals(trangThai);
            if (!hopLe) {
                throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Trạng thái không hợp lệ");
            }
            payload.setTrangThai(trangThai);
        }
    }
}
