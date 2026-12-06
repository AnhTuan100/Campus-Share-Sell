package com.campus.share.entity;

import jakarta.persistence.*;
import lombok.Getter;
import lombok.Setter;

import java.time.LocalDateTime;

@Entity
@Table(name = "tin_nhan", indexes = @Index(name = "ix_tin_nhan_room_id", columnList = "phong_chat_id,id"))
@Getter @Setter
public class TinNhan {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    // ID phòng chat chứa tin nhắn này
    @Column(name = "phong_chat_id", nullable = false)
    private Long phongChatId;

    // Người gửi tin nhắn
    @Column(name = "nguoi_gui_id", nullable = false)
    private Long nguoiGuiId;

    @Enumerated(EnumType.STRING)
    @Column(name = "loai_tin_nhan", nullable = false)
    private LoaiTinNhan loaiTinNhan;

    // Nội dung tin nhắn text
    @Column(name = "noi_dung", columnDefinition = "TEXT")
    private String noiDung;

    // Vĩ độ, dùng khi loaiTinNhan = LOCATION
    @Column(name = "vi_do")
    private Double viDo;

    // Kinh độ, dùng khi loaiTinNhan = LOCATION
    @Column(name = "kinh_do")
    private Double kinhDo;

    @Column(name = "thoi_gian_gui")
    private LocalDateTime thoiGianGui;

    @PrePersist
    public void truocKhiLuu() {
        this.thoiGianGui = LocalDateTime.now();

        if (this.loaiTinNhan == null) {
            this.loaiTinNhan = LoaiTinNhan.TEXT;
        }
    }

    public TinNhan() {
    }

    public TinNhan(Long phongChatId, Long nguoiGuiId, LoaiTinNhan loaiTinNhan, String noiDung) {
        this.phongChatId = phongChatId;
        this.nguoiGuiId = nguoiGuiId;
        this.loaiTinNhan = loaiTinNhan;
        this.noiDung = noiDung;
    }
}
