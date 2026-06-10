package com.campus.share.service;

import com.campus.share.entity.GiaoDich;
import com.campus.share.entity.NguoiDung;
import com.campus.share.entity.SanPham;
import com.campus.share.repository.GiaoDichRepository;
import com.campus.share.repository.NguoiDungRepository;
import com.campus.share.repository.SanPhamRepository;
import org.junit.jupiter.api.Test;
import org.springframework.http.HttpStatus;
import org.springframework.web.server.ResponseStatusException;

import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

class GiaoDichServiceTest {

    @Test
    void nguoiThueKhongDuocKetThucGiaoDichThue() {
        GiaoDichRepository giaoDichRepository = mock(GiaoDichRepository.class);
        SanPhamRepository sanPhamRepository = mock(SanPhamRepository.class);

        NguoiDung nguoiThueDangNhap = new NguoiDung();
        nguoiThueDangNhap.setId(10L);
        UserService userService = new UserService(mock(NguoiDungRepository.class)) {
            @Override
            public NguoiDung getAuthenticatedUser() {
                return nguoiThueDangNhap;
            }
        };

        NguoiDung nguoiChoThue = new NguoiDung();
        nguoiChoThue.setId(20L);

        SanPham sanPham = new SanPham();
        sanPham.setId(100L);
        sanPham.setLoai(SanPhamService.LOAI_RENT);
        sanPham.setNguoiDung(nguoiChoThue);

        GiaoDich giaoDich = new GiaoDich();
        giaoDich.setId(5L);
        giaoDich.setSanPham(sanPham);
        giaoDich.setNguoiMua(nguoiThueDangNhap);
        giaoDich.setTrangThai(GiaoDichService.TRANG_THAI_DANG_THUE);

        when(giaoDichRepository.findById(5L)).thenReturn(Optional.of(giaoDich));

        GiaoDichService service = new GiaoDichService(
                giaoDichRepository,
                sanPhamRepository,
                userService
        );

        assertThatThrownBy(() -> service.ketThucGiaoDich(5L))
                .isInstanceOf(ResponseStatusException.class)
                .extracting("statusCode")
                .isEqualTo(HttpStatus.FORBIDDEN);
    }
}
