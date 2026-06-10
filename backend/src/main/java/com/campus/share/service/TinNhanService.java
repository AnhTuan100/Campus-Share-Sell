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
                        "Không tìm thấy phòng chat"
                ));

        if (!coQuyenTruyCapPhong(nguoiGui, phongChat)) {
            throw new ResponseStatusException(
                    HttpStatus.FORBIDDEN,
                    "Bạn không có quyền gửi tin nhắn trong phòng chat này"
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
        NguoiDung nguoiDung = userService.getAuthenticatedUser();
        PhongChat phongChat = phongChatRepository.findById(phongChatId)
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.NOT_FOUND,
                        "Không tìm thấy phòng chat"
                ));

        if (!coQuyenTruyCapPhong(nguoiDung, phongChat)) {
            throw new ResponseStatusException(
                    HttpStatus.FORBIDDEN,
                    "Bạn không có quyền xem tin nhắn trong phòng chat này"
            );
        }

        return tinNhanRepository.findByPhongChatIdOrderByThoiGianGuiAsc(phongChatId);
    }

    private boolean coQuyenTruyCapPhong(NguoiDung nguoiDung, PhongChat phongChat) {
        if (NguoiDung.ROLE_ADMIN.equalsIgnoreCase(nguoiDung.getRole())) {
            return true;
        }

        return nguoiDung.getId().equals(phongChat.getNguoiMuaId())
                || nguoiDung.getId().equals(phongChat.getNguoiBanId());
    }
}
