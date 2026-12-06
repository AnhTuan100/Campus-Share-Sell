package com.campus.share.dto;

import com.campus.share.entity.SanPham;

import java.math.BigDecimal;

public record SanPhamSummaryResponse(
        Long id, String tieuDe, String moTa, BigDecimal gia, String loai,
        String trangThai, NguoiDang nguoiDung, SanPhamResponse.DanhMucResponse danhMuc, String hinhAnh
) {
    public record NguoiDang(Long id, String tenNguoiDung) {}

    public static SanPhamSummaryResponse from(SanPham product) {
        var seller = product.getNguoiDung();
        var category = product.getDanhMuc();
        return new SanPhamSummaryResponse(product.getId(), product.getTieuDe(), product.getMoTa(),
                product.getGia(), product.getLoai(), product.getTrangThai(),
                seller == null ? null : new NguoiDang(seller.getId(), seller.getTenNguoiDung()),
                category == null ? null : new SanPhamResponse.DanhMucResponse(category.getId(), category.getTenDanhMuc()),
                product.getHinhAnh());
    }
}
