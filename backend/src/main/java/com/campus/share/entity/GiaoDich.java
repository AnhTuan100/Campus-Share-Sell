package com.campus.share.entity;

import com.fasterxml.jackson.annotation.JsonIncludeProperties;
import jakarta.persistence.*;
import lombok.AllArgsConstructor;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.math.BigDecimal;
import java.time.LocalDate;

@Entity
@Table(name = "giao_dich")
@AllArgsConstructor
@NoArgsConstructor
@Getter
@Setter
public class GiaoDich {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne
    @JoinColumn(name = "san_pham_id", nullable = false)
    @JsonIncludeProperties({"id", "tieuDe", "hinhAnh", "gia", "loai", "trangThai"})
    private SanPham sanPham;

    @ManyToOne
    @JoinColumn(name = "nguoi_mua_id", nullable = false)
    @JsonIncludeProperties({"id", "tenNguoiDung"})
    private NguoiDung nguoiMua;

    @Column(name = "ngay_bat_dau")
    private LocalDate ngayBatDau;

    @Column(name = "ngay_ket_thuc")
    private LocalDate ngayKetThuc;

    @Column(name = "tong_tien", nullable = false)
    private BigDecimal tongTien;

    @Column(name = "trang_thai_thanh_toan")
    private String trangThaiThanhToan;

    @Column(name = "trang_thai")
    private String trangThai = "DANG_THUE";
}
