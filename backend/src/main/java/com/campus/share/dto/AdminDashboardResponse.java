package com.campus.share.dto;

import lombok.AllArgsConstructor;
import lombok.Getter;

@Getter
@AllArgsConstructor
public class AdminDashboardResponse {
    private long tongNguoiDung;
    private long tongSanPham;
    private long tongDanhMuc;
    private long tongGiaoDich;
}
