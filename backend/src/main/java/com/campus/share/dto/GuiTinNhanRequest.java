package com.campus.share.dto;

import com.campus.share.entity.LoaiTinNhan;
import lombok.Getter;
import lombok.Setter;

@Getter @Setter
public class GuiTinNhanRequest {

    private Long phongChatId;
    private Long nguoiGuiId;
    private LoaiTinNhan loaiTinNhan;
    private String noiDung;
    private Double viDo;
    private Double kinhDo;
}

