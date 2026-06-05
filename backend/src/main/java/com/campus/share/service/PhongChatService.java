package com.campus.share.service;

import com.campus.share.dto.TaoPhongChatRequest;
import com.campus.share.dto.PhongChatNguoiMuaResponse;
import com.campus.share.entity.NguoiDung;
import com.campus.share.entity.PhongChat;
import com.campus.share.entity.SanPham;
import com.campus.share.repository.NguoiDungRepository;
import com.campus.share.repository.PhongChatRepository;
import com.campus.share.repository.SanPhamRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

import java.util.List;

@Service
@RequiredArgsConstructor
public class PhongChatService {

    private final PhongChatRepository phongChatRepository;
    private final SanPhamRepository sanPhamRepository;
    private final NguoiDungRepository nguoiDungRepository;

    public PhongChat taoHoacLayPhongChat(TaoPhongChatRequest request) {
        SanPham sanPham = sanPhamRepository.findById(request.getSanPhamId())
                .orElseThrow(() -> new RuntimeException("Không tìm thấy sản phẩm"));

        Long nguoiBanId = sanPham.getNguoiDung().getId();

        return phongChatRepository
                .findBySanPhamIdAndNguoiMuaIdAndNguoiBanId(
                        request.getSanPhamId(),
                        request.getNguoiMuaId(),
                        nguoiBanId
                )
                .orElseGet(() -> {
                    PhongChat phongChat = new PhongChat();
                    phongChat.setSanPhamId(request.getSanPhamId());
                    phongChat.setNguoiMuaId(request.getNguoiMuaId());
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
                .orElseThrow(() -> new RuntimeException("Khong tim thay nguoi mua"));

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
