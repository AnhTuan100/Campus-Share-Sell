package com.campus.share.dto;

import com.campus.share.entity.TinNhan;
import com.campus.share.entity.LoaiTinNhan;
import java.time.LocalDateTime;

public record TinNhanResponse(Long id, Long phongChatId, Long nguoiGuiId, LoaiTinNhan loaiTinNhan,
                             String noiDung, Double viDo, Double kinhDo, LocalDateTime thoiGianGui) {
    public static TinNhanResponse from(TinNhan message) {
        return new TinNhanResponse(message.getId(), message.getPhongChatId(), message.getNguoiGuiId(),
                message.getLoaiTinNhan(), message.getNoiDung(), message.getViDo(), message.getKinhDo(), message.getThoiGianGui());
    }
}
