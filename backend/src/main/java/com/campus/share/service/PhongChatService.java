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
import org.springframework.web.server.ResponseStatusException;

import java.util.List;

@Service
@RequiredArgsConstructor
public class PhongChatService {

    private final PhongChatRepository phongChatRepository;
    private final SanPhamRepository sanPhamRepository;
    private final NguoiDungRepository nguoiDungRepository;
    private final UserService userService;

    public PhongChat taoHoacLayPhongChat(TaoPhongChatRequest request) {
        NguoiDung nguoiMua = userService.getAuthenticatedUser();

        SanPham sanPham = sanPhamRepository.findById(request.getSanPhamId())
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.NOT_FOUND,
                        "Khong tim thay san pham"
                ));

        Long nguoiBanId = sanPham.getNguoiDung().getId();
        if (nguoiBanId.equals(nguoiMua.getId())) {
            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "Ban khong the tu chat voi bai dang cua minh"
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
        return phongChatRepository.findBySanPhamId(sanPhamId)
                .stream()
                .map(this::mapToNguoiMuaResponse)
                .toList();
    }

    private PhongChatNguoiMuaResponse mapToNguoiMuaResponse(PhongChat phongChat) {
        NguoiDung nguoiMua = nguoiDungRepository.findById(phongChat.getNguoiMuaId())
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.NOT_FOUND,
                        "Khong tim thay nguoi mua"
                ));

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
}
