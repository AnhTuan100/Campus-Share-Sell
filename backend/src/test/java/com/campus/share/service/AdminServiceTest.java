package com.campus.share.service;

import com.campus.share.dto.AdminDashboardResponse;
import com.campus.share.repository.DanhMucRepository;
import com.campus.share.repository.GiaoDichRepository;
import com.campus.share.repository.NguoiDungRepository;
import com.campus.share.repository.SanPhamRepository;
import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

class AdminServiceTest {

    @Test
    void layThongKeDashboardTraVeSoLieuTongQuan() {
        NguoiDungRepository nguoiDungRepository = mock(NguoiDungRepository.class);
        SanPhamRepository sanPhamRepository = mock(SanPhamRepository.class);
        DanhMucRepository danhMucRepository = mock(DanhMucRepository.class);
        GiaoDichRepository giaoDichRepository = mock(GiaoDichRepository.class);

        when(nguoiDungRepository.count()).thenReturn(3L);
        when(sanPhamRepository.count()).thenReturn(8L);
        when(danhMucRepository.count()).thenReturn(4L);
        when(giaoDichRepository.count()).thenReturn(5L);

        AdminService adminService = new AdminService(
                nguoiDungRepository,
                sanPhamRepository,
                danhMucRepository,
                giaoDichRepository
        );

        AdminDashboardResponse response = adminService.layThongKeDashboard();

        assertThat(response.getTongNguoiDung()).isEqualTo(3L);
        assertThat(response.getTongSanPham()).isEqualTo(8L);
        assertThat(response.getTongDanhMuc()).isEqualTo(4L);
        assertThat(response.getTongGiaoDich()).isEqualTo(5L);
    }
}
