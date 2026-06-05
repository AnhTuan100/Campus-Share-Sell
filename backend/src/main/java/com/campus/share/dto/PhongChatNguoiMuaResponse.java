package com.campus.share.dto;

import lombok.AllArgsConstructor;
import lombok.Getter;
import lombok.Setter;

import java.time.LocalDateTime;

@Getter
@Setter
@AllArgsConstructor
public class PhongChatNguoiMuaResponse {
    private Long id;
    private Long sanPhamId;
    private Long nguoiMuaId;
    private Long nguoiBanId;
    private String tenNguoiMua;
    private String emailNguoiMua;
    private String sdtNguoiMua;
    private LocalDateTime thoiGianTao;
}
