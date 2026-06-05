package com.campus.share.entity;

import jakarta.persistence.*;
import lombok.Getter;
import lombok.Setter;

import java.time.LocalDateTime;

@Entity
@Table(name = "phong_chat")
@Getter @Setter
public class PhongChat {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    // Sản phẩm đang được hỏi mua / thuê
    @Column(name = "san_pham_id", nullable = false)
    private Long sanPhamId;

    // Người mua hoặc người thuê
    @Column(name = "nguoi_mua_id", nullable = false)
    private Long nguoiMuaId;

    // Người bán hoặc người cho thuê
    @Column(name = "nguoi_ban_id", nullable = false)
    private Long nguoiBanId;

    @Column(name = "thoi_gian_tao")
    private LocalDateTime thoiGianTao;

    @PrePersist
    public void truocKhiLuu() {
        this.thoiGianTao = LocalDateTime.now();
    }

    public PhongChat() {
    }

    public PhongChat(Long sanPhamId, Long nguoiMuaId, Long nguoiBanId) {
        this.sanPhamId = sanPhamId;
        this.nguoiMuaId = nguoiMuaId;
        this.nguoiBanId = nguoiBanId;
    }
}
