package com.campus.share.service;

import com.campus.share.dto.GuiTinNhanRequest;
import com.campus.share.entity.LoaiTinNhan;
import com.campus.share.entity.TinNhan;
import com.campus.share.repository.PhongChatRepository;
import com.campus.share.repository.TinNhanRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

import java.util.List;

@Service
@RequiredArgsConstructor
public class TinNhanService {

    private final TinNhanRepository tinNhanRepository;
    private final PhongChatRepository phongChatRepository;

    public TinNhan guiTinNhan(GuiTinNhanRequest request) {
        phongChatRepository.findById(request.getPhongChatId())
                .orElseThrow(() -> new RuntimeException("Không tìm thấy phòng chat"));

        TinNhan tinNhan = new TinNhan();
        tinNhan.setPhongChatId(request.getPhongChatId());
        tinNhan.setNguoiGuiId(request.getNguoiGuiId());
        tinNhan.setLoaiTinNhan(
                request.getLoaiTinNhan() != null
                        ? request.getLoaiTinNhan()
                        : LoaiTinNhan.TEXT
        );
        tinNhan.setNoiDung(request.getNoiDung());
        tinNhan.setViDo(request.getViDo());
        tinNhan.setKinhDo(request.getKinhDo());

        return tinNhanRepository.save(tinNhan);
    }

    public List<TinNhan> layTinNhanTheoPhongChat(Long phongChatId) {
        return tinNhanRepository.findByPhongChatIdOrderByThoiGianGuiAsc(phongChatId);
    }
}
