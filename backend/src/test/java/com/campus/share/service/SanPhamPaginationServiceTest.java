package com.campus.share.service;

import com.campus.share.config.GlobalExceptionHandler;
import com.campus.share.controller.SanPhamController;
import com.campus.share.entity.NguoiDung;
import com.campus.share.entity.SanPham;
import com.campus.share.repository.NguoiDungRepository;
import com.campus.share.repository.SanPhamRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.mockito.ArgumentCaptor;
import org.springframework.data.domain.PageImpl;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.http.HttpStatus;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;
import org.springframework.web.server.ResponseStatusException;

import java.math.BigDecimal;
import java.util.List;

import static org.assertj.core.api.Assertions.*;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

class SanPhamPaginationServiceTest {
    private SanPhamRepository products;
    private SanPhamService service;
    private SanPham product;

    @BeforeEach
    void setUp() {
        products = mock(SanPhamRepository.class);
        NguoiDung user = new NguoiDung();
        user.setId(42L);
        user.setTenNguoiDung("Seller");
        user.setEmail("private@example.com");
        user.setRole("USER");
        UserService auth = new UserService(mock(NguoiDungRepository.class)) {
            @Override public NguoiDung getAuthenticatedUser() { return user; }
        };
        product = new SanPham();
        product.setId(20L);
        product.setTieuDe("Sách");
        product.setGia(BigDecimal.TEN);
        product.setNguoiDung(user);
        service = new SanPhamService(products, null, null, auth, null);
        when(products.findByTrangThai(anyString(), any(Pageable.class))).thenAnswer(call ->
                new PageImpl<>(List.of(product), call.getArgument(1), 25));
        when(products.findByTieuDeContainingIgnoreCaseAndTrangThai(anyString(), anyString(), any(Pageable.class)))
                .thenAnswer(call -> new PageImpl<>(List.of(product), call.getArgument(2), 25));
        when(products.findByNguoiDungId(anyLong(), any(Pageable.class))).thenAnswer(call ->
                new PageImpl<>(List.of(product), call.getArgument(1), 25));
    }

    @Test
    void publicPageUsesBoundedStableOrderingAndAvailableFilter() {
        var result = service.getPage(1, 12, null);
        ArgumentCaptor<Pageable> pageable = ArgumentCaptor.forClass(Pageable.class);
        verify(products).findByTrangThai(eq("AVAILABLE"), pageable.capture());
        assertThat(pageable.getValue().getPageNumber()).isEqualTo(1);
        assertThat(pageable.getValue().getPageSize()).isEqualTo(12);
        assertThat(pageable.getValue().getSort().getOrderFor("id").getDirection()).isEqualTo(Sort.Direction.DESC);
        assertThat(result.page()).isEqualTo(1);
        assertThat(result.totalItems()).isEqualTo(25);
        assertThat(result.totalPages()).isEqualTo(3);
        assertThat(result.items().getFirst().id()).isEqualTo(20L);
    }

    @Test
    void searchIsTrimmedAndBlankSearchUsesTheDefaultPage() {
        service.getPage(0, 12, "  Sách  ");
        verify(products).findByTieuDeContainingIgnoreCaseAndTrangThai(eq("Sách"), eq("AVAILABLE"), any(Pageable.class));
        service.getPage(0, 12, "   ");
        verify(products).findByTrangThai(eq("AVAILABLE"), any(Pageable.class));
    }

    @ParameterizedTest
    @CsvSource({"-1,12", "0,0", "0,-1", "0,101"})
    void invalidPageParametersNeverQueryTheDatabase(int page, int size) {
        assertThatThrownBy(() -> service.getPage(page, size, null))
                .isInstanceOf(ResponseStatusException.class)
                .extracting("statusCode").isEqualTo(HttpStatus.BAD_REQUEST);
        verifyNoInteractions(products);
    }

    @Test
    void oversizedSearchIsRejectedBeforeQuerying() {
        assertThatThrownBy(() -> service.getPage(0, 12, "a".repeat(256)))
                .isInstanceOf(ResponseStatusException.class)
                .extracting("statusCode").isEqualTo(HttpStatus.BAD_REQUEST);
        verifyNoInteractions(products);
    }

    @Test
    void personalPageUsesTheAuthenticatedUserRatherThanAClientUserId() {
        service.getMyPostsPage(0, 12);
        verify(products).findByNguoiDungId(eq(42L), any(Pageable.class));
        verify(products, never()).findByTrangThai(anyString(), any(Pageable.class));
    }

    @Test
    void anOutOfRangePageKeepsTheTotalSoTheClientCanRecover() {
        when(products.findByTrangThai(anyString(), any(Pageable.class))).thenAnswer(call ->
                new PageImpl<SanPham>(List.of(), call.getArgument(1), 25));
        var result = service.getPage(9, 12, null);
        assertThat(result.items()).isEmpty();
        assertThat(result.page()).isEqualTo(9);
        assertThat(result.totalItems()).isEqualTo(25);
        assertThat(result.totalPages()).isEqualTo(3);
    }

    @Test
    void pageEndpointBindsDefaultsAndDoesNotExposeSellerContactDetails() throws Exception {
        var mvc = MockMvcBuilders.standaloneSetup(new SanPhamController(service))
                .setControllerAdvice(new GlobalExceptionHandler()).build();
        mvc.perform(get("/api/san-pham/page"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.page").value(0)).andExpect(jsonPath("$.size").value(12))
                .andExpect(jsonPath("$.items[0].nguoiDung.id").value(42))
                .andExpect(jsonPath("$.items[0].nguoiDung.email").doesNotExist())
                .andExpect(jsonPath("$.items[0].nguoiDung.role").doesNotExist());
        mvc.perform(get("/api/san-pham/page").param("size", "101"))
                .andExpect(status().isBadRequest());
    }
}
