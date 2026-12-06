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
import java.util.ArrayList;
import java.util.Collections;
import com.campus.share.dto.TinNhanPageResponse;
import com.campus.share.dto.TinNhanResponse;
import org.springframework.data.domain.PageRequest;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.transaction.annotation.Isolation;

@Service
@RequiredArgsConstructor
public class TinNhanService {
    @Transactional(readOnly = true, isolation = Isolation.READ_COMMITTED)
    public TinNhanPageResponse layTrang(Long roomId, int size, Long beforeId, Long afterId) {
        NguoiDung user = userService.getAuthenticatedUser();
        if (roomId == null || roomId <= 0 || size < 1 || size > 100
                || (beforeId != null && beforeId <= 0) || (afterId != null && afterId < 0)
                || (beforeId != null && afterId != null)) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Trang tin nhắn hoặc con trỏ không hợp lệ");
        }
        PhongChat room = phongChatRepository.findById(roomId)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Không tìm thấy phòng chat"));
        if (!coQuyenTruyCapPhong(user, room)) {
            throw new ResponseStatusException(HttpStatus.FORBIDDEN, "Bạn không có quyền xem tin nhắn trong phòng chat này");
        }
        var limit = PageRequest.of(0, size + 1);
        List<TinNhan> rows = afterId != null
                ? tinNhanRepository.findByPhongChatIdAndIdGreaterThanOrderByIdAsc(roomId, afterId, limit)
                : beforeId != null
                ? tinNhanRepository.findByPhongChatIdAndIdLessThanOrderByIdDesc(roomId, beforeId, limit)
                : tinNhanRepository.findByPhongChatIdOrderByIdDesc(roomId, limit);
        var selected = new ArrayList<>(rows.subList(0, Math.min(size, rows.size())));
        if (afterId == null) Collections.reverse(selected);
        var items = selected.stream().map(TinNhanResponse::from).toList();
        return new TinNhanPageResponse(items, rows.size() > size,
                items.isEmpty() ? null : items.getFirst().id(), items.isEmpty() ? null : items.getLast().id());
    }

    private static final int MAX_NOI_DUNG_LENGTH = 5000;

    private final TinNhanRepository tinNhanRepository;
    private final PhongChatRepository phongChatRepository;
    private final UserService userService;

    @Transactional(isolation = Isolation.READ_COMMITTED)
    public TinNhan guiTinNhan(GuiTinNhanRequest request) {
        NguoiDung nguoiGui = userService.getAuthenticatedUser();
        validateGuiTinNhan(request);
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

        // Sequence allocation is not commit order. Hold a room lock through commit so an
        // after-ID reader cannot advance past an earlier, still-uncommitted room message.
        phongChat = phongChatRepository.findLockedById(request.getPhongChatId())
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Không tìm thấy phòng chat"));
        if (!coQuyenTruyCapPhong(nguoiGui, phongChat)) {
            throw new ResponseStatusException(HttpStatus.FORBIDDEN, "Bạn không có quyền gửi tin nhắn trong phòng chat này");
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
        if (tinNhan.getLoaiTinNhan() == LoaiTinNhan.LOCATION) {
            tinNhan.setViDo(request.getViDo());
            tinNhan.setKinhDo(request.getKinhDo());
        }

        return tinNhanRepository.save(tinNhan);
    }

    private void validateGuiTinNhan(GuiTinNhanRequest request) {
        if (request == null || request.getPhongChatId() == null || request.getPhongChatId() <= 0) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Phòng chat không hợp lệ");
        }

        String noiDung = request.getNoiDung();
        if (noiDung != null && noiDung.length() > MAX_NOI_DUNG_LENGTH) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Nội dung tin nhắn không được vượt quá 5000 ký tự");
        }

        if (request.getLoaiTinNhan() == LoaiTinNhan.LOCATION) {
            Double viDo = request.getViDo();
            Double kinhDo = request.getKinhDo();
            if (viDo == null || kinhDo == null
                    || !Double.isFinite(viDo) || !Double.isFinite(kinhDo)
                    || viDo < -90 || viDo > 90 || kinhDo < -180 || kinhDo > 180) {
                throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Tọa độ vị trí không hợp lệ");
            }
        } else if (noiDung == null || noiDung.isBlank()) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Nội dung tin nhắn không được để trống");
        }
    }

    @Transactional(readOnly = true, isolation = Isolation.READ_COMMITTED)
    public List<TinNhanResponse> layTinNhanTheoPhongChat(Long phongChatId) {
        return layTrang(phongChatId, 50, null, null).items();
    }

    private boolean coQuyenTruyCapPhong(NguoiDung nguoiDung, PhongChat phongChat) {
        if (NguoiDung.ROLE_ADMIN.equalsIgnoreCase(nguoiDung.getRole())) {
            return true;
        }

        return nguoiDung.getId().equals(phongChat.getNguoiMuaId())
                || nguoiDung.getId().equals(phongChat.getNguoiBanId());
    }
}
