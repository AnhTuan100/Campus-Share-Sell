package com.campus.share.service;

import com.campus.share.dto.GuiTinNhanRequest;
import com.campus.share.entity.NguoiDung;
import com.campus.share.entity.PhongChat;
import com.campus.share.entity.TinNhan;
import com.campus.share.repository.PhongChatRepository;
import com.campus.share.repository.TinNhanRepository;
import org.junit.jupiter.api.Test;

import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

class TinNhanServiceTest {

    @Test
    void guiTinNhanLayNguoiGuiTuTaiKhoanDangNhapThayViRequest() {
        TinNhanRepository tinNhanRepository = mock(TinNhanRepository.class);
        PhongChatRepository phongChatRepository = mock(PhongChatRepository.class);
        NguoiDung nguoiDungDangNhap = new NguoiDung();
        nguoiDungDangNhap.setId(44L);
        UserService userService = new UserService(mock(com.campus.share.repository.NguoiDungRepository.class)) {
            @Override
            public NguoiDung getAuthenticatedUser() {
                return nguoiDungDangNhap;
            }
        };

        GuiTinNhanRequest request = new GuiTinNhanRequest();
        request.setPhongChatId(7L);
        request.setNguoiGuiId(999L);
        request.setNoiDung("Xin chao");

        PhongChat phongChat = new PhongChat();
        phongChat.setNguoiMuaId(44L);
        phongChat.setNguoiBanId(55L);

        when(phongChatRepository.findById(7L)).thenReturn(Optional.of(phongChat));
        when(tinNhanRepository.save(any(TinNhan.class))).thenAnswer(invocation -> invocation.getArgument(0));

        TinNhanService service = new TinNhanService(
                tinNhanRepository,
                phongChatRepository,
                userService
        );

        TinNhan tinNhan = service.guiTinNhan(request);

        assertThat(tinNhan.getNguoiGuiId()).isEqualTo(44L);
    }
}
