package com.campus.share.service;

import com.campus.share.dto.TaoPhongChatRequest;
import com.campus.share.entity.NguoiDung;
import com.campus.share.entity.PhongChat;
import com.campus.share.entity.SanPham;
import com.campus.share.repository.NguoiDungRepository;
import com.campus.share.repository.PhongChatRepository;
import com.campus.share.repository.SanPhamRepository;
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
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

class PhongChatServiceTest {

    @Test
    void taoPhongChatRequestKhongNhanNguoiMuaIdTuClient() {
        assertThat(Arrays.stream(TaoPhongChatRequest.class.getDeclaredFields())
                .map(Field::getName))
                .doesNotContain("nguoiMuaId");
    }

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

        when(sanPhamRepository.findByIdForUpdate(10L)).thenReturn(Optional.of(sanPham));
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

    @Test
    void chuBaiDangDuocXemDanhSachPhongChatTheoSanPham() {
        PhongChatRepository phongChatRepository = mock(PhongChatRepository.class);
        SanPhamRepository sanPhamRepository = mock(SanPhamRepository.class);
        NguoiDungRepository nguoiDungRepository = mock(NguoiDungRepository.class);
        NguoiDung nguoiBanDangNhap = nguoiDung(20L, NguoiDung.ROLE_USER);
        UserService userService = userServiceDangNhap(nguoiBanDangNhap);

        NguoiDung nguoiBan = nguoiDung(20L, NguoiDung.ROLE_USER);
        SanPham sanPham = new SanPham();
        sanPham.setId(10L);
        sanPham.setNguoiDung(nguoiBan);

        NguoiDung nguoiMua = nguoiDung(30L, NguoiDung.ROLE_USER);
        nguoiMua.setTenNguoiDung("Người mua");
        nguoiMua.setEmail("buyer@example.com");
        nguoiMua.setSdt("0900000000");

        PhongChat phongChat = new PhongChat();
        phongChat.setId(88L);
        phongChat.setSanPhamId(10L);
        phongChat.setNguoiMuaId(30L);
        phongChat.setNguoiBanId(20L);

        when(sanPhamRepository.findById(10L)).thenReturn(Optional.of(sanPham));
        when(phongChatRepository.findBySanPhamId(10L)).thenReturn(List.of(phongChat));
        when(nguoiDungRepository.findAllById(List.of(30L))).thenReturn(List.of(nguoiMua));

        PhongChatService service = new PhongChatService(
                phongChatRepository,
                sanPhamRepository,
                nguoiDungRepository,
                userService
        );

        var ketQua = service.layPhongChatTheoSanPham(10L);

        assertThat(ketQua).hasSize(1);
        assertThat(ketQua.getFirst().getTenNguoiMua()).isEqualTo("Người mua");
    }

    @Test
    void nguoiKhongSoHuuSanPhamKhongDuocXemDanhSachPhongChat() {
        PhongChatRepository phongChatRepository = mock(PhongChatRepository.class);
        SanPhamRepository sanPhamRepository = mock(SanPhamRepository.class);
        NguoiDungRepository nguoiDungRepository = mock(NguoiDungRepository.class);
        UserService userService = userServiceDangNhap(nguoiDung(99L, NguoiDung.ROLE_USER));

        SanPham sanPham = new SanPham();
        sanPham.setId(10L);
        sanPham.setNguoiDung(nguoiDung(20L, NguoiDung.ROLE_USER));

        when(sanPhamRepository.findById(10L)).thenReturn(Optional.of(sanPham));

        PhongChatService service = new PhongChatService(
                phongChatRepository,
                sanPhamRepository,
                nguoiDungRepository,
                userService
        );

        assertThatThrownBy(() -> service.layPhongChatTheoSanPham(10L))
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

    private static UserService userServiceDangNhap(NguoiDung nguoiDungDangNhap) {
        return new UserService(mock(NguoiDungRepository.class)) {
            @Override
            public NguoiDung getAuthenticatedUser() {
                return nguoiDungDangNhap;
            }
        };
    }
}
