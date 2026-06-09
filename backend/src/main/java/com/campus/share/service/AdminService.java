package com.campus.share.service;

import com.campus.share.dto.AdminDashboardResponse;
import com.campus.share.repository.DanhMucRepository;
import com.campus.share.repository.GiaoDichRepository;
import com.campus.share.repository.NguoiDungRepository;
import com.campus.share.repository.SanPhamRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

@Service
@RequiredArgsConstructor
public class AdminService {

    private final NguoiDungRepository nguoiDungRepository;
    private final SanPhamRepository sanPhamRepository;
    private final DanhMucRepository danhMucRepository;
    private final GiaoDichRepository giaoDichRepository;

    public AdminDashboardResponse layThongKeDashboard() {
        return new AdminDashboardResponse(
                nguoiDungRepository.count(),
                sanPhamRepository.count(),
                danhMucRepository.count(),
                giaoDichRepository.count()
        );
    }
}
