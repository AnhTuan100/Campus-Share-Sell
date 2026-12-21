package com.campus.share.service;

import com.campus.share.dto.SanPhamRequest;
import com.campus.share.dto.SanPhamResponse;
import com.campus.share.dto.SanPhamSummaryResponse;
import com.campus.share.entity.DanhMuc;
import com.campus.share.entity.NguoiDung;
import com.campus.share.entity.SanPham;
import com.campus.share.controller.SanPhamController;
import com.campus.share.config.GlobalExceptionHandler;
import com.campus.share.repository.NguoiDungRepository;
import com.campus.share.repository.SanPhamRepository;
import tools.jackson.databind.ObjectMapper;
import tools.jackson.databind.JsonNode;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;
import org.springframework.http.MediaType;
import org.springframework.mock.web.MockMultipartFile;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;
import org.springframework.web.multipart.MultipartFile;

import java.math.BigDecimal;
import java.nio.charset.StandardCharsets;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.*;
import static org.mockito.ArgumentMatchers.any;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

class SanPhamDtoValidationTest {
    private final ObjectMapper mapper = new ObjectMapper();

    private SanPham product() {
        SanPham product = new SanPham();
        product.setId(1L);
        product.setTieuDe("Book");
        product.setGia(BigDecimal.TEN);
        product.setLoai("SALE");
        product.setTrangThai("AVAILABLE");
        product.setHinhAnh("https://example.com/book.jpg");
        product.setDanhMuc(new DanhMuc(2L, "Books"));
        product.setNguoiDung(new NguoiDung(3L, "seller", "test-password-hash", "Seller", "0900000000", "seller@example.com", "USER"));
        return product;
    }

    @Test
    void publicDetailKeepsProductFieldsAndOnlyShowsSellerIdAndDisplayName() {
        var product = product();
        JsonNode response = mapper.valueToTree(SanPhamResponse.from(product));
        JsonNode summary = mapper.valueToTree(SanPhamSummaryResponse.from(product));
        assertThat(response).isEqualTo(summary);
        assertThat(mapper.valueToTree(SanPhamResponse.from(product)).path("nguoiDung").has("matKhau"))
                .isFalse();
    }

    @Test
    void pagedSummaryIncludesOnlySellerIdAndName() {
        var json = mapper.valueToTree(SanPhamSummaryResponse.from(product()));
        assertThat(json.path("nguoiDung").size()).isEqualTo(2);
        assertThat(json.path("nguoiDung").path("id").asLong()).isEqualTo(3L);
        assertThat(json.path("nguoiDung").path("tenNguoiDung").asText()).isEqualTo("Seller");
        assertThat(json.toString()).doesNotContain("test-password-hash", "seller@example.com", "0900000000", "taiKhoan", "role");
    }

    @Test
    void requestCannotSetProductIdOwnerOrCategoryName() throws Exception {
        String body = """
                {"id":999,"nguoiDung":{"id":999,"role":"ADMIN"},"tieuDe":"Book",
                 "gia":10,"loai":"SALE","danhMuc":{"id":2,"tenDanhMuc":"Injected"}}
                """;
        var entity = mapper.readValue(body, SanPhamRequest.class).toEntity();
        assertThat(entity.getId()).isNull();
        assertThat(entity.getNguoiDung()).isNull();
        assertThat(entity.getDanhMuc().getId()).isEqualTo(2L);
        assertThat(entity.getDanhMuc().getTenDanhMuc()).isNull();
    }

    @Test
    void nullableRelationsAndDescriptionRemainNullable() {
        SanPham product = product();
        product.setNguoiDung(null);
        product.setDanhMuc(null);
        assertThat(SanPhamResponse.from(product).nguoiDung()).isNull();
        assertThat(SanPhamSummaryResponse.from(product).danhMuc()).isNull();
        assertThat(SanPhamSummaryResponse.from(product).moTa()).isNull();
    }

    @ParameterizedTest
    @ValueSource(booleans = {false, true})
    void jsonAndMultipartCreationStillBindTheExistingPayload(boolean upload) throws Exception {
        NguoiDung seller = product().getNguoiDung();
        UserService auth = new UserService(mock(NguoiDungRepository.class)) {
            @Override public NguoiDung getAuthenticatedUser() { return seller; }
        };
        SanPhamRepository products = mock(SanPhamRepository.class);
        when(products.save(any(SanPham.class))).thenAnswer(call -> {
            SanPham saved = call.getArgument(0);
            saved.setId(1L);
            return saved;
        });
        CloudinaryService images = new CloudinaryService(new ImageUploadValidator(), mock(CloudinaryUploadClient.class)) {
            @Override public String uploadAnh(MultipartFile image) { return "https://example.com/uploaded.jpg"; }
        };
        var service = new SanPhamService(products, null, null, auth, images);
        var mvc = MockMvcBuilders.standaloneSetup(new SanPhamController(service))
                .setControllerAdvice(new GlobalExceptionHandler()).build();
        String body = """
                {"id":999,"nguoiDung":{"id":999},"tieuDe":"Book","gia":10,
                 "loai":"SALE","hinhAnh":"https://example.com/book.jpg","danhMuc":{"id":2}}
                """;
        var request = upload
                ? multipart("/api/san-pham")
                    .file(new MockMultipartFile("sanPham", "", "application/json", body.getBytes(StandardCharsets.UTF_8)))
                    .file(new MockMultipartFile("anh", "book.jpg", "image/jpeg", new byte[]{1}))
                : post("/api/san-pham").contentType(MediaType.APPLICATION_JSON).content(body);
        mvc.perform(request).andExpect(status().isOk())
                .andExpect(jsonPath("$.id").value(1))
                .andExpect(jsonPath("$.nguoiDung.id").value(3))
                .andExpect(jsonPath("$.nguoiDung.matKhau").doesNotExist())
                .andExpect(jsonPath("$.hinhAnh").value(upload
                        ? "https://example.com/uploaded.jpg" : "https://example.com/book.jpg"));
    }
}
