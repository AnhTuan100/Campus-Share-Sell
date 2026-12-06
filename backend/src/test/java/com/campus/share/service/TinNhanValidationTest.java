package com.campus.share.service;

import com.campus.share.dto.GuiTinNhanRequest;
import com.campus.share.entity.LoaiTinNhan;
import com.campus.share.entity.NguoiDung;
import com.campus.share.entity.PhongChat;
import com.campus.share.entity.TinNhan;
import com.campus.share.repository.PhongChatRepository;
import com.campus.share.repository.NguoiDungRepository;
import com.campus.share.repository.TinNhanRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.Arguments;
import org.junit.jupiter.params.provider.MethodSource;
import org.junit.jupiter.params.provider.NullAndEmptySource;
import org.junit.jupiter.params.provider.NullSource;
import org.junit.jupiter.params.provider.ValueSource;
import org.springframework.http.HttpStatus;
import org.springframework.web.server.ResponseStatusException;

import java.util.Optional;
import java.util.stream.Stream;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

class TinNhanValidationTest {
    private TinNhanRepository tinNhanRepository;
    private PhongChatRepository phongChatRepository;
    private TinNhanService service;
    private GuiTinNhanRequest request;

    @BeforeEach
    void setUp() {
        tinNhanRepository = mock(TinNhanRepository.class);
        phongChatRepository = mock(PhongChatRepository.class);
        NguoiDung member = new NguoiDung();
        member.setId(44L);
        member.setRole(NguoiDung.ROLE_USER);
        UserService userService = new UserService(mock(NguoiDungRepository.class)) {
            @Override
            public NguoiDung getAuthenticatedUser() {
                return member;
            }
        };
        PhongChat room = new PhongChat();
        room.setNguoiMuaId(44L);
        room.setNguoiBanId(55L);
        when(phongChatRepository.findById(7L)).thenReturn(Optional.of(room));
        when(phongChatRepository.findLockedById(7L)).thenReturn(Optional.of(room));
        when(tinNhanRepository.save(any(TinNhan.class))).thenAnswer(call -> call.getArgument(0));
        service = new TinNhanService(tinNhanRepository, phongChatRepository, userService);
        request = new GuiTinNhanRequest();
        request.setPhongChatId(7L);
        request.setNoiDung("Xin chào");
    }

    @Test
    void nullRequestReturnsBadRequest() {
        assertInvalid(null);
    }

    @ParameterizedTest
    @NullSource
    @ValueSource(longs = {0, -1})
    void roomIdMustBePositive(Long roomId) {
        request.setPhongChatId(roomId);
        assertInvalid(request);
        verify(phongChatRepository, never()).findById(any());
    }

    @ParameterizedTest
    @NullAndEmptySource
    @ValueSource(strings = {"   ", "\t\n", "\u2003"})
    void textMustNotBeBlank(String content) {
        request.setNoiDung(content);
        assertInvalid(request);
    }

    @ParameterizedTest
    @ValueSource(strings = {"TEXT", "LOCATION"})
    void contentOverLimitIsRejected(String type) {
        request.setLoaiTinNhan(LoaiTinNhan.valueOf(type));
        request.setNoiDung("a".repeat(5001));
        request.setViDo(10.0);
        request.setKinhDo(106.0);
        assertInvalid(request);
    }

    @Test
    void textAtLimitAndOmittedTypeAreAccepted() {
        request.setNoiDung("a".repeat(5000));
        TinNhan result = service.guiTinNhan(request);
        assertThat(result.getNoiDung()).hasSize(5000);
        assertThat(result.getLoaiTinNhan()).isEqualTo(LoaiTinNhan.TEXT);
        assertThat(result.getNguoiGuiId()).isEqualTo(44L);
    }

    @ParameterizedTest
    @MethodSource("invalidCoordinates")
    void locationNeedsFiniteCoordinatesInRange(Double latitude, Double longitude) {
        request.setLoaiTinNhan(LoaiTinNhan.LOCATION);
        request.setViDo(latitude);
        request.setKinhDo(longitude);
        assertInvalid(request);
    }

    static Stream<Arguments> invalidCoordinates() {
        return Stream.of(
                Arguments.of(null, 106.0), Arguments.of(10.0, null),
                Arguments.of(-90.1, 106.0), Arguments.of(90.1, 106.0),
                Arguments.of(10.0, -180.1), Arguments.of(10.0, 180.1),
                Arguments.of(Double.NaN, 106.0), Arguments.of(10.0, Double.NaN),
                Arguments.of(Double.POSITIVE_INFINITY, 106.0),
                Arguments.of(Double.NEGATIVE_INFINITY, 106.0),
                Arguments.of(10.0, Double.POSITIVE_INFINITY),
                Arguments.of(10.0, Double.NEGATIVE_INFINITY));
    }

    @ParameterizedTest
    @MethodSource("validCoordinates")
    void locationAcceptsBoundariesAndOptionalDescription(double latitude, double longitude) {
        request.setLoaiTinNhan(LoaiTinNhan.LOCATION);
        request.setNoiDung(null);
        request.setViDo(latitude);
        request.setKinhDo(longitude);

        TinNhan result = service.guiTinNhan(request);

        assertThat(result.getLoaiTinNhan()).isEqualTo(LoaiTinNhan.LOCATION);
        assertThat(result.getViDo()).isEqualTo(latitude);
        assertThat(result.getKinhDo()).isEqualTo(longitude);
        verify(tinNhanRepository).save(result);
    }

    static Stream<Arguments> validCoordinates() {
        return Stream.of(Arguments.of(0.0, 0.0), Arguments.of(-90.0, -180.0),
                Arguments.of(90.0, 180.0), Arguments.of(10.0, 106.0));
    }

    @Test
    void textDoesNotPersistUnrequestedCoordinates() {
        request.setViDo(10.0);
        request.setKinhDo(106.0);
        TinNhan result = service.guiTinNhan(request);
        assertThat(result.getViDo()).isNull();
        assertThat(result.getKinhDo()).isNull();
    }

    private void assertInvalid(GuiTinNhanRequest invalid) {
        assertThatThrownBy(() -> service.guiTinNhan(invalid))
                .isInstanceOf(ResponseStatusException.class)
                .extracting("statusCode").isEqualTo(HttpStatus.BAD_REQUEST);
        verify(tinNhanRepository, never()).save(any());
    }
}
