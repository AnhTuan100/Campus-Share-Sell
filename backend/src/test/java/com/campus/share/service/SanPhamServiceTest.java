package com.campus.share.service;

import com.campus.share.entity.SanPham;
import com.campus.share.repository.GiaoDichRepository;
import com.campus.share.repository.NguoiDungRepository;
import com.campus.share.repository.SanPhamRepository;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

class SanPhamServiceTest {

    @Test
    void danhSachCongKhaiChiHienSanPhamDangSanSang() {
        SanPhamRepository sanPhamRepository = mock(SanPhamRepository.class);
        GiaoDichRepository giaoDichRepository = mock(GiaoDichRepository.class);
        UserService userService = new UserService(mock(NguoiDungRepository.class));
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
                userService
        );

        List<SanPham> result = service.getAllSanPham();

        assertThat(result).containsExactly(sanPhamAvailable);
        verify(sanPhamRepository).findByTrangThaiOrderByIdDesc(SanPhamService.TRANG_THAI_AVAILABLE);
    }
}
