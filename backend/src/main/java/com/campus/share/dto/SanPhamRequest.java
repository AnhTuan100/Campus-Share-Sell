package com.campus.share.dto;

import com.campus.share.entity.DanhMuc;
import com.campus.share.entity.SanPham;
import com.fasterxml.jackson.annotation.JsonIgnoreProperties;

import java.math.BigDecimal;

@JsonIgnoreProperties(ignoreUnknown = true)
public record SanPhamRequest(
        String tieuDe, String moTa, BigDecimal gia, String loai,
        String trangThai, String hinhAnh, DanhMucId danhMuc
) {
    @JsonIgnoreProperties(ignoreUnknown = true)
    public record DanhMucId(Long id) {}

    public SanPham toEntity() {
        SanPham product = new SanPham();
        product.setTieuDe(tieuDe);
        product.setMoTa(moTa);
        product.setGia(gia);
        product.setLoai(loai);
        product.setTrangThai(trangThai);
        product.setHinhAnh(hinhAnh);
        if (danhMuc != null) {
            DanhMuc category = new DanhMuc();
            category.setId(danhMuc.id());
            product.setDanhMuc(category);
        }
        return product;
    }
}
