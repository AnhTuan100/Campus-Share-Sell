package com.campus.share.service;

import com.campus.share.dto.TaoPhongChatRequest;
import com.campus.share.entity.NguoiDung;
import com.campus.share.entity.PhongChat;
import com.campus.share.entity.SanPham;
import com.campus.share.repository.NguoiDungRepository;
import com.campus.share.repository.PhongChatRepository;
import com.campus.share.repository.SanPhamRepository;
import org.junit.jupiter.api.Test;

import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

class PhongChatServiceTest {

    @Test
    void taoPhongChatLayNguoiMuaTuTaiKhoanDangNhapThayViRequest() {
        PhongChatRepository phongChatRepository = mock(PhongChatRepository.class);
        SanPhamRepository sanPhamRepository = mock(SanPhamRepository.class);
        NguoiDungRepository nguoiDungRepository = mock(NguoiDungRepository.class);
        NguoiDung nguoiMuaDangNhap = new NguoiDung();
        nguoiMuaDangNhap.setId(30L);
        UserService userService = new UserService(mock(NguoiDungRepository.class)) {
            @Override
            public NguoiDung getAuthenticatedUser() {
                return nguoiMuaDangNhap;
            }
        };

        NguoiDung nguoiBan = new NguoiDung();
        nguoiBan.setId(20L);
        SanPham sanPham = new SanPham();
        sanPham.setId(10L);
        sanPham.setNguoiDung(nguoiBan);

        TaoPhongChatRequest request = new TaoPhongChatRequest();
        request.setSanPhamId(10L);
        request.setNguoiMuaId(999L);

        when(sanPhamRepository.findById(10L)).thenReturn(Optional.of(sanPham));
        when(phongChatRepository.findBySanPhamIdAndNguoiMuaIdAndNguoiBanId(10L, 30L, 20L))
                .thenReturn(Optional.empty());
        when(phongChatRepository.save(any(PhongChat.class))).thenAnswer(invocation -> invocation.getArgument(0));

        PhongChatService service = new PhongChatService(
                phongChatRepository,
                sanPhamRepository,
                nguoiDungRepository,
                userService
        );

        PhongChat phongChat = service.taoHoacLayPhongChat(request);

        assertThat(phongChat.getNguoiMuaId()).isEqualTo(30L);
        verify(phongChatRepository).findBySanPhamIdAndNguoiMuaIdAndNguoiBanId(10L, 30L, 20L);
    }
}
