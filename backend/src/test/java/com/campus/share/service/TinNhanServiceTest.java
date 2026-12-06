package com.campus.share.service;

import com.campus.share.dto.GuiTinNhanRequest;
import com.campus.share.entity.LoaiTinNhan;
import com.campus.share.entity.NguoiDung;
import com.campus.share.entity.PhongChat;
import com.campus.share.entity.TinNhan;
import com.campus.share.repository.PhongChatRepository;
import com.campus.share.repository.TinNhanRepository;
import org.junit.jupiter.api.Test;
import org.springframework.http.HttpStatus;
import org.springframework.web.server.ResponseStatusException;

import java.lang.reflect.Field;
import java.util.Arrays;
import java.util.List;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

class TinNhanServiceTest {

    @Test
    void guiTinNhanRequestKhongNhanNguoiGuiIdTuClient() {
        assertThat(Arrays.stream(GuiTinNhanRequest.class.getDeclaredFields())
                .map(Field::getName))
                .doesNotContain("nguoiGuiId");
    }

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
        request.setNoiDung("Xin chao");

        PhongChat phongChat = new PhongChat();
        phongChat.setNguoiMuaId(44L);
        phongChat.setNguoiBanId(55L);

        when(phongChatRepository.findById(7L)).thenReturn(Optional.of(phongChat));
        when(phongChatRepository.findLockedById(7L)).thenReturn(Optional.of(phongChat));
        when(tinNhanRepository.save(any(TinNhan.class))).thenAnswer(invocation -> invocation.getArgument(0));

        TinNhanService service = new TinNhanService(
                tinNhanRepository,
                phongChatRepository,
                userService
        );

        TinNhan tinNhan = service.guiTinNhan(request);

        assertThat(tinNhan.getNguoiGuiId()).isEqualTo(44L);
    }

    @Test
    void nguoiTrongPhongDuocDocTinNhan() {
        TinNhanRepository tinNhanRepository = mock(TinNhanRepository.class);
        PhongChatRepository phongChatRepository = mock(PhongChatRepository.class);
        NguoiDung nguoiBanDangNhap = nguoiDung(55L, NguoiDung.ROLE_USER);
        UserService userService = userServiceDangNhap(nguoiBanDangNhap);

        PhongChat phongChat = phongChat(44L, 55L);
        TinNhan tinNhan = new TinNhan(7L, 44L, LoaiTinNhan.TEXT, "Xin chao");

        when(phongChatRepository.findById(7L)).thenReturn(Optional.of(phongChat));
        when(tinNhanRepository.findByPhongChatIdOrderByIdDesc(7L, org.springframework.data.domain.PageRequest.of(0, 51)))
                .thenReturn(List.of(tinNhan));

        TinNhanService service = new TinNhanService(
                tinNhanRepository,
                phongChatRepository,
                userService
        );

        var ketQua = service.layTinNhanTheoPhongChat(7L);

        assertThat(ketQua).extracting("noiDung").containsExactly("Xin chao");
    }

    @Test
    void nguoiNgoaiPhongKhongDuocDocTinNhan() {
        TinNhanRepository tinNhanRepository = mock(TinNhanRepository.class);
        PhongChatRepository phongChatRepository = mock(PhongChatRepository.class);
        UserService userService = userServiceDangNhap(nguoiDung(99L, NguoiDung.ROLE_USER));

        when(phongChatRepository.findById(7L)).thenReturn(Optional.of(phongChat(44L, 55L)));

        TinNhanService service = new TinNhanService(
                tinNhanRepository,
                phongChatRepository,
                userService
        );

        assertThatThrownBy(() -> service.layTinNhanTheoPhongChat(7L))
                .isInstanceOf(ResponseStatusException.class)
                .extracting("statusCode")
                .isEqualTo(HttpStatus.FORBIDDEN);
    }

    @Test
    void nguoiNgoaiPhongKhongDuocGuiTinNhan() {
        TinNhanRepository tinNhanRepository = mock(TinNhanRepository.class);
        PhongChatRepository phongChatRepository = mock(PhongChatRepository.class);
        UserService userService = userServiceDangNhap(nguoiDung(99L, NguoiDung.ROLE_USER));
        GuiTinNhanRequest request = new GuiTinNhanRequest();
        request.setPhongChatId(7L);
        request.setNoiDung("Xin chao");

        when(phongChatRepository.findById(7L)).thenReturn(Optional.of(phongChat(44L, 55L)));

        TinNhanService service = new TinNhanService(
                tinNhanRepository,
                phongChatRepository,
                userService
        );

        assertThatThrownBy(() -> service.guiTinNhan(request))
                .isInstanceOf(ResponseStatusException.class)
                .extracting("statusCode")
                .isEqualTo(HttpStatus.FORBIDDEN);
    }

    private static NguoiDung nguoiDung(Long id, String role) {
        NguoiDung nguoiDung = new NguoiDung();
        nguoiDung.setId(id);
        nguoiDung.setRole(role);
        return nguoiDung;
    }

    private static PhongChat phongChat(Long nguoiMuaId, Long nguoiBanId) {
        PhongChat phongChat = new PhongChat();
        phongChat.setNguoiMuaId(nguoiMuaId);
        phongChat.setNguoiBanId(nguoiBanId);
        return phongChat;
    }

    private static UserService userServiceDangNhap(NguoiDung nguoiDungDangNhap) {
        return new UserService(mock(com.campus.share.repository.NguoiDungRepository.class)) {
            @Override
            public NguoiDung getAuthenticatedUser() {
                return nguoiDungDangNhap;
            }
        };
    }
}
