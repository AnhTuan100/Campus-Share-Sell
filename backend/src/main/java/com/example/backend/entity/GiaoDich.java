package com.example.backend.entity;

import jakarta.persistence.*;
import lombok.Getter;
import lombok.Setter;

import java.math.BigDecimal;
import java.time.LocalDate;

@Entity
@Table(name = "giao_dich")
@Getter
@Setter
public class GiaoDich {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne
    @JoinColumn(name = "san_pham_id", nullable = false)
    private SanPham sanPham;

    @ManyToOne
    @JoinColumn(name = "nguoi_mua_id", nullable = false)
    private NguoiDung nguoiMua;

    private LocalDate ngayBatDau;
    private LocalDate ngayKetThuc;

    @Column(nullable = false)
    private BigDecimal tongTien;

    private String trangThaiThanhToan;
}
