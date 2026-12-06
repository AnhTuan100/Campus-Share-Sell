package com.campus.share.service;

import com.campus.share.entity.DanhMuc;
import com.campus.share.entity.NguoiDung;
import com.campus.share.entity.SanPham;
import com.campus.share.repository.GiaoDichRepository;
import com.campus.share.repository.NguoiDungRepository;
import com.campus.share.repository.SanPhamRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;
import org.springframework.http.HttpStatus;
import org.springframework.mock.web.MockMultipartFile;
import org.springframework.web.server.ResponseStatusException;
import org.springframework.web.multipart.MultipartFile;

import java.math.BigDecimal;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

class SanPhamImageUpdateTest {
    private SanPhamRepository sanPhamRepository;
    private RecordingCloudinaryService cloudinaryService;
    private SanPhamService service;
    private NguoiDung caller;
    private SanPham existing;
    private SanPham payload;
    private MockMultipartFile image;

    @BeforeEach
    void setUp() {
        sanPhamRepository = mock(SanPhamRepository.class);
        cloudinaryService = new RecordingCloudinaryService();
        UserService userService = new UserService(mock(NguoiDungRepository.class)) {
            @Override
            public NguoiDung getAuthenticatedUser() {
                return caller;
            }
        };
        caller = new NguoiDung();
        caller.setId(10L);
        caller.setRole(NguoiDung.ROLE_USER);
        GiaoDichRepository giaoDichRepository = mock(GiaoDichRepository.class);
        service = new SanPhamService(sanPhamRepository, giaoDichRepository,
                new GiaoDichService(giaoDichRepository, sanPhamRepository, userService),
                userService, cloudinaryService);

        existing = new SanPham();
        existing.setId(1L);
        existing.setNguoiDung(caller);
        existing.setHinhAnh("https://example.com/old.jpg");
        when(sanPhamRepository.findById(1L)).thenReturn(Optional.of(existing));
        when(sanPhamRepository.save(any(SanPham.class))).thenAnswer(call -> call.getArgument(0));

        DanhMuc category = new DanhMuc();
        category.setId(2L);
        payload = new SanPham();
        payload.setTieuDe(" Sách cũ ");
        payload.setGia(BigDecimal.valueOf(50000));
        payload.setLoai("SALE");
        payload.setTrangThai("AVAILABLE");
        payload.setDanhMuc(category);
        image = new MockMultipartFile("anh", "book.jpg", "image/jpeg", new byte[]{1, 2});
    }

    @Test
    void unauthorizedUpdateNeverUploadsOrSaves() {
        NguoiDung owner = new NguoiDung();
        owner.setId(20L);
        existing.setNguoiDung(owner);

        assertThatThrownBy(() -> service.capNhatSanPhamCoAnh(1L, payload, image))
                .isInstanceOf(ResponseStatusException.class)
                .extracting("statusCode").isEqualTo(HttpStatus.FORBIDDEN);
        assertThat(cloudinaryService.uploadCount).isZero();
        verify(sanPhamRepository, never()).save(any());
    }

    @Test
    void missingProductNeverUploadsOrSaves() {
        when(sanPhamRepository.findById(1L)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> service.capNhatSanPhamCoAnh(1L, payload, image))
                .isInstanceOf(ResponseStatusException.class)
                .extracting("statusCode").isEqualTo(HttpStatus.NOT_FOUND);
        assertThat(cloudinaryService.uploadCount).isZero();
        verify(sanPhamRepository, never()).save(any());
    }

    @Test
    void invalidPayloadNeverUploadsOrSaves() {
        payload.setGia(BigDecimal.ZERO);

        assertThatThrownBy(() -> service.capNhatSanPhamCoAnh(1L, payload, image))
                .isInstanceOf(ResponseStatusException.class)
                .extracting("statusCode").isEqualTo(HttpStatus.BAD_REQUEST);
        assertThat(cloudinaryService.uploadCount).isZero();
        verify(sanPhamRepository, never()).save(any());
    }

    @ParameterizedTest
    @ValueSource(strings = {"USER", "ADMIN"})
    void ownerAndAdminCanReplaceImage(String role) {
        caller.setRole(role);
        if (NguoiDung.ROLE_ADMIN.equals(role)) {
            NguoiDung owner = new NguoiDung();
            owner.setId(20L);
            existing.setNguoiDung(owner);
        }

        SanPham saved = service.capNhatSanPhamCoAnh(1L, payload, image);

        assertThat(saved.getHinhAnh()).isEqualTo("https://example.com/new.jpg");
        assertThat(saved.getTieuDe()).isEqualTo("Sách cũ");
        assertThat(cloudinaryService.uploadCount).isEqualTo(1);
        assertThat(cloudinaryService.lastImage).isSameAs(image);
        verify(sanPhamRepository).save(existing);
    }

    @ParameterizedTest
    @ValueSource(booleans = {true, false})
    void absentOrEmptyImagePreservesCurrentUrl(boolean emptyFile) {
        payload.setHinhAnh("https://example.com/client-value.jpg");
        MockMultipartFile replacement = emptyFile
                ? new MockMultipartFile("anh", new byte[0]) : null;

        SanPham saved = service.capNhatSanPhamCoAnh(1L, payload, replacement);

        assertThat(saved.getHinhAnh()).isEqualTo("https://example.com/old.jpg");
        assertThat(cloudinaryService.uploadCount).isZero();
    }

    @Test
    void jsonUpdateStillRejectsOtherUsers() {
        NguoiDung owner = new NguoiDung();
        owner.setId(20L);
        existing.setNguoiDung(owner);

        assertThatThrownBy(() -> service.capNhatSanPham(1L, payload))
                .isInstanceOf(ResponseStatusException.class)
                .extracting("statusCode").isEqualTo(HttpStatus.FORBIDDEN);
        verify(sanPhamRepository, never()).save(any());
    }

    private static class RecordingCloudinaryService extends CloudinaryService {
        private RecordingCloudinaryService() { super(new ImageUploadValidator(), mock(CloudinaryUploadClient.class)); }
        private int uploadCount;
        private MultipartFile lastImage;
        private RuntimeException failure;

        @Override
        public String uploadAnh(MultipartFile image) {
            uploadCount++;
            lastImage = image;
            if (failure != null) throw failure;
            return "https://example.com/new.jpg";
        }
    }

    @ParameterizedTest @ValueSource(booleans = {true, false})
    void failedUploadCannotSaveNewOrChangedProductData(boolean update) {
        cloudinaryService.failure = new ResponseStatusException(HttpStatus.BAD_GATEWAY, "Provider unavailable");
        assertThatThrownBy(() -> {
            if (update) service.capNhatSanPhamCoAnh(1L, payload, image);
            else service.themSanPhamCoAnh(payload, image);
        }).isInstanceOf(ResponseStatusException.class);
        verify(sanPhamRepository, never()).save(any());
        assertThat(existing.getHinhAnh()).isEqualTo("https://example.com/old.jpg");
    }
}
