package com.campus.share.dto;

import com.campus.share.entity.SanPham;

import java.math.BigDecimal;

public record SanPhamResponse(
        Long id, String tieuDe, String moTa, BigDecimal gia, String loai,
        String trangThai, NguoiDang nguoiDung, DanhMucResponse danhMuc, String hinhAnh
) {
    public record NguoiDang(Long id, String tenNguoiDung) {}
    public record DanhMucResponse(Long id, String tenDanhMuc) {}

    public static SanPhamResponse from(SanPham product) {
        var seller = product.getNguoiDung();
        var category = product.getDanhMuc();
        return new SanPhamResponse(product.getId(), product.getTieuDe(), product.getMoTa(),
                product.getGia(), product.getLoai(), product.getTrangThai(),
                seller == null ? null : new NguoiDang(seller.getId(), seller.getTenNguoiDung()),
                category == null ? null : new DanhMucResponse(category.getId(), category.getTenDanhMuc()),
                product.getHinhAnh());
    }
}
