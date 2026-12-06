package com.campus.share.service;

import com.campus.share.entity.SanPham;
import com.campus.share.entity.DanhMuc;
import com.campus.share.entity.NguoiDung;
import com.campus.share.repository.GiaoDichRepository;
import com.campus.share.repository.NguoiDungRepository;
import com.campus.share.repository.SanPhamRepository;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.mock.web.MockMultipartFile;

import java.math.BigDecimal;
import java.util.List;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.argThat;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

class SanPhamServiceTest {

    @AfterEach
    void clearSecurityContext() {
        SecurityContextHolder.clearContext();
    }

    @Test
    void danhSachCongKhaiChiHienSanPhamDangSanSang() {
        SanPhamRepository sanPhamRepository = mock(SanPhamRepository.class);
        GiaoDichRepository giaoDichRepository = mock(GiaoDichRepository.class);
        UserService userService = new UserService(mock(NguoiDungRepository.class));
        CloudinaryService cloudinaryService = new CloudinaryService(new ImageUploadValidator(), mock(CloudinaryUploadClient.class));
        GiaoDichService giaoDichService = new GiaoDichService(
                giaoDichRepository,
                sanPhamRepository,
                userService
        );

        SanPham sanPhamAvailable = new SanPham();
        sanPhamAvailable.setId(1L);
        sanPhamAvailable.setTrangThai(SanPhamService.TRANG_THAI_AVAILABLE);

        when(sanPhamRepository.findByTrangThaiOrderByIdDesc(SanPhamService.TRANG_THAI_AVAILABLE))
                .thenReturn(List.of(sanPhamAvailable));

        SanPhamService service = new SanPhamService(
                sanPhamRepository,
                giaoDichRepository,
                giaoDichService,
                userService,
                cloudinaryService
        );

        List<SanPham> result = service.getAllSanPham();

        assertThat(result).containsExactly(sanPhamAvailable);
        verify(sanPhamRepository).findByTrangThaiOrderByIdDesc(SanPhamService.TRANG_THAI_AVAILABLE);
    }

    @Test
    void themSanPhamCoAnhUploadCloudinaryVaLuuUrlAnh() {
        SanPhamRepository sanPhamRepository = mock(SanPhamRepository.class);
        GiaoDichRepository giaoDichRepository = mock(GiaoDichRepository.class);
        NguoiDungRepository nguoiDungRepository = mock(NguoiDungRepository.class);
        UserService userService = new UserService(nguoiDungRepository);
        MockMultipartFile[] anhDaUpload = new MockMultipartFile[1];
        CloudinaryService cloudinaryService = new CloudinaryService(new ImageUploadValidator(), mock(CloudinaryUploadClient.class)) {
            @Override
            public String uploadAnh(org.springframework.web.multipart.MultipartFile anh) {
                anhDaUpload[0] = (MockMultipartFile) anh;
                return "https://res.cloudinary.com/demo/image/upload/sach.jpg";
            }
        };
        GiaoDichService giaoDichService = new GiaoDichService(
                giaoDichRepository,
                sanPhamRepository,
                userService
        );

        NguoiDung nguoiDung = new NguoiDung();
        nguoiDung.setId(10L);
        nguoiDung.setTaiKhoan("seller");
        when(nguoiDungRepository.findByTaiKhoan("seller")).thenReturn(Optional.of(nguoiDung));
        when(sanPhamRepository.save(any(SanPham.class))).thenAnswer(invocation -> invocation.getArgument(0));
        SecurityContextHolder.getContext().setAuthentication(
                new UsernamePasswordAuthenticationToken("seller", null, List.of())
        );

        DanhMuc danhMuc = new DanhMuc();
        danhMuc.setId(2L);
        SanPham sanPham = new SanPham();
        sanPham.setTieuDe(" Sách cũ ");
        sanPham.setMoTa("Còn dùng tốt");
        sanPham.setGia(BigDecimal.valueOf(50000));
        sanPham.setLoai("sale");
        sanPham.setDanhMuc(danhMuc);

        MockMultipartFile anh = new MockMultipartFile(
                "anh",
                "sach.jpg",
                "image/jpeg",
                "du-lieu-anh".getBytes()
        );

        SanPham result = new SanPhamService(
                sanPhamRepository,
                giaoDichRepository,
                giaoDichService,
                userService,
                cloudinaryService
        ).themSanPhamCoAnh(sanPham, anh);

        assertThat(result.getHinhAnh()).isEqualTo("https://res.cloudinary.com/demo/image/upload/sach.jpg");
        assertThat(result.getNguoiDung()).isEqualTo(nguoiDung);
        assertThat(result.getTrangThai()).isEqualTo(SanPhamService.TRANG_THAI_AVAILABLE);
        assertThat(anhDaUpload[0]).isEqualTo(anh);
        verify(sanPhamRepository).save(argThat(saved ->
                "Sách cũ".equals(saved.getTieuDe())
                        && "SALE".equals(saved.getLoai())
                        && "https://res.cloudinary.com/demo/image/upload/sach.jpg".equals(saved.getHinhAnh())
        ));
    }
}
