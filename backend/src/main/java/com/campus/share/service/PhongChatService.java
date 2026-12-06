package com.campus.share.service;

import com.campus.share.dto.PhongChatNguoiMuaResponse;
import com.campus.share.dto.TaoPhongChatRequest;
import com.campus.share.entity.NguoiDung;
import com.campus.share.entity.PhongChat;
import com.campus.share.entity.SanPham;
import com.campus.share.repository.NguoiDungRepository;
import com.campus.share.repository.PhongChatRepository;
import com.campus.share.repository.SanPhamRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Isolation;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import java.util.List;
import java.util.Map;
import java.util.function.Function;
import java.util.stream.Collectors;

@Service
@RequiredArgsConstructor
public class PhongChatService {

    private final PhongChatRepository phongChatRepository;
    private final SanPhamRepository sanPhamRepository;
    private final NguoiDungRepository nguoiDungRepository;
    private final UserService userService;

    @Transactional(isolation = Isolation.READ_COMMITTED)
    public PhongChat taoHoacLayPhongChat(TaoPhongChatRequest request) {
        if (request == null || request.getSanPhamId() == null || request.getSanPhamId() <= 0) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Mã sản phẩm không hợp lệ");
        }
        NguoiDung nguoiMua = userService.getAuthenticatedUser();

        SanPham sanPham = sanPhamRepository.findByIdForUpdate(request.getSanPhamId())
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.NOT_FOUND,
                        "Không tìm thấy sản phẩm"
                ));

        Long nguoiBanId = sanPham.getNguoiDung().getId();
        if (nguoiBanId.equals(nguoiMua.getId())) {
            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "Bạn không thể tự chat với bài đăng của mình"
            );
        }

        return phongChatRepository
                .findBySanPhamIdAndNguoiMuaIdAndNguoiBanId(
                        request.getSanPhamId(),
                        nguoiMua.getId(),
                        nguoiBanId
                )
                .orElseGet(() -> {
                    PhongChat phongChat = new PhongChat();
                    phongChat.setSanPhamId(request.getSanPhamId());
                    phongChat.setNguoiMuaId(nguoiMua.getId());
                    phongChat.setNguoiBanId(nguoiBanId);
                    return phongChatRepository.save(phongChat);
                });
    }

    public List<PhongChatNguoiMuaResponse> layPhongChatTheoSanPham(Long sanPhamId) {
        NguoiDung nguoiDungHienTai = userService.getAuthenticatedUser();
        SanPham sanPham = sanPhamRepository.findById(sanPhamId)
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.NOT_FOUND,
                        "Không tìm thấy sản phẩm"
                ));

        if (!coQuyenXemPhongChat(nguoiDungHienTai, sanPham)) {
            throw new ResponseStatusException(
                    HttpStatus.FORBIDDEN,
                    "Bạn không có quyền xem danh sách phòng chat của bài đăng này"
            );
        }

        List<PhongChat> phongChats = phongChatRepository.findBySanPhamId(sanPhamId);
        if (phongChats.isEmpty()) {
            return List.of();
        }
        List<Long> nguoiMuaIds = phongChats.stream().map(PhongChat::getNguoiMuaId).distinct().toList();
        Map<Long, NguoiDung> nguoiMuaTheoId = nguoiDungRepository.findAllById(nguoiMuaIds).stream()
                .collect(Collectors.toMap(NguoiDung::getId, Function.identity()));

        return phongChats.stream()
                .map(phongChat -> mapToNguoiMuaResponse(phongChat, nguoiMuaTheoId))
                .toList();
    }

    private PhongChatNguoiMuaResponse mapToNguoiMuaResponse(PhongChat phongChat, Map<Long, NguoiDung> nguoiMuaTheoId) {
        NguoiDung nguoiMua = nguoiMuaTheoId.get(phongChat.getNguoiMuaId());
        if (nguoiMua == null) {
            throw new ResponseStatusException(HttpStatus.NOT_FOUND, "Không tìm thấy người mua");
        }

        return new PhongChatNguoiMuaResponse(
                phongChat.getId(),
                phongChat.getSanPhamId(),
                phongChat.getNguoiMuaId(),
                phongChat.getNguoiBanId(),
                nguoiMua.getTenNguoiDung(),
                nguoiMua.getEmail(),
                nguoiMua.getSdt(),
                phongChat.getThoiGianTao()
        );
    }

    private boolean coQuyenXemPhongChat(NguoiDung nguoiDung, SanPham sanPham) {
        if (NguoiDung.ROLE_ADMIN.equalsIgnoreCase(nguoiDung.getRole())) {
            return true;
        }

        return sanPham.getNguoiDung() != null
                && sanPham.getNguoiDung().getId() != null
                && sanPham.getNguoiDung().getId().equals(nguoiDung.getId());
    }
}
