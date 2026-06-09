package com.campus.share.service;

import com.campus.share.dto.GuiTinNhanRequest;
import com.campus.share.entity.LoaiTinNhan;
import com.campus.share.entity.NguoiDung;
import com.campus.share.entity.PhongChat;
import com.campus.share.entity.TinNhan;
import com.campus.share.repository.PhongChatRepository;
import com.campus.share.repository.TinNhanRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.web.server.ResponseStatusException;

import java.util.List;

@Service
@RequiredArgsConstructor
public class TinNhanService {

    private final TinNhanRepository tinNhanRepository;
    private final PhongChatRepository phongChatRepository;
    private final UserService userService;

    public TinNhan guiTinNhan(GuiTinNhanRequest request) {
        NguoiDung nguoiGui = userService.getAuthenticatedUser();
        PhongChat phongChat = phongChatRepository.findById(request.getPhongChatId())
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.NOT_FOUND,
                        "Khong tim thay phong chat"
                ));

        boolean laNguoiTrongPhong = nguoiGui.getId().equals(phongChat.getNguoiMuaId())
                || nguoiGui.getId().equals(phongChat.getNguoiBanId());
        if (!laNguoiTrongPhong) {
            throw new ResponseStatusException(
                    HttpStatus.FORBIDDEN,
                    "Ban khong co quyen gui tin nhan trong phong chat nay"
            );
        }

        TinNhan tinNhan = new TinNhan();
        tinNhan.setPhongChatId(request.getPhongChatId());
        tinNhan.setNguoiGuiId(nguoiGui.getId());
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
