package com.campus.share.service;

import com.campus.share.entity.NguoiDung;
import com.campus.share.entity.PhongChat;
import com.campus.share.entity.SanPham;
import com.campus.share.repository.NguoiDungRepository;
import com.campus.share.repository.PhongChatRepository;
import com.campus.share.repository.SanPhamRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.http.HttpStatus;
import org.springframework.web.server.ResponseStatusException;

import java.util.List;
import java.util.Optional;
import java.util.stream.IntStream;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyLong;
import static org.mockito.Mockito.*;

class PhongChatPerformanceTest {
    private NguoiDungRepository users;
    private PhongChatRepository rooms;
    private PhongChatService service;
    private NguoiDung caller;
    private List<NguoiDung> buyers;

    @BeforeEach
    void setUp() {
        users = mock(NguoiDungRepository.class);
        rooms = mock(PhongChatRepository.class);
        SanPhamRepository products = mock(SanPhamRepository.class);
        caller = new NguoiDung();
        caller.setId(1L);
        caller.setRole(NguoiDung.ROLE_USER);
        UserService auth = new UserService(mock(NguoiDungRepository.class)) {
            @Override
            public NguoiDung getAuthenticatedUser() {
                return caller;
            }
        };
        SanPham product = new SanPham();
        product.setId(10L);
        product.setNguoiDung(caller);
        when(products.findById(10L)).thenReturn(Optional.of(product));
        buyers = IntStream.range(0, 100).mapToObj(i -> {
            NguoiDung buyer = new NguoiDung();
            buyer.setId(100L + i);
            buyer.setTenNguoiDung("Buyer " + i);
            return buyer;
        }).toList();
        List<PhongChat> chatRooms = buyers.stream().map(buyer -> {
            PhongChat room = new PhongChat(10L, buyer.getId(), 1L);
            room.setId(buyer.getId());
            return room;
        }).toList();
        when(rooms.findBySanPhamId(10L)).thenReturn(chatRooms);
        when(users.findById(anyLong())).thenAnswer(call -> buyers.stream()
                .filter(buyer -> buyer.getId().equals(call.getArgument(0))).findFirst());
        when(users.findAllById(any())).thenReturn(buyers.reversed());
        service = new PhongChatService(rooms, products, users, auth);
    }

    @Test
    void oneBuyerReadForOneHundredRoomsPreservesRoomOrder() {
        var result = service.layPhongChatTheoSanPham(10L);
        long reads = mockingDetails(users).getInvocations().stream()
                .filter(call -> List.of("findById", "findAllById").contains(call.getMethod().getName()))
                .count();
        System.out.println("Buyer repository reads for 100 rooms: " + reads);
        assertThat(result).hasSize(100);
        assertThat(result.getFirst().getTenNguoiMua()).isEqualTo("Buyer 0");
        assertThat(result.getLast().getTenNguoiMua()).isEqualTo("Buyer 99");
        assertThat(reads).isEqualTo(1);
        verify(users, never()).findById(anyLong());
    }

    @Test
    void noBuyerReadForAnEmptyRoomList() {
        when(rooms.findBySanPhamId(10L)).thenReturn(List.of());
        assertThat(service.layPhongChatTheoSanPham(10L)).isEmpty();
        verifyNoInteractions(users);
    }

    @Test
    void aMissingBuyerStillProducesNotFound() {
        buyers = buyers.subList(1, buyers.size());
        when(users.findAllById(any())).thenReturn(buyers);
        assertThatThrownBy(() -> service.layPhongChatTheoSanPham(10L))
                .isInstanceOf(ResponseStatusException.class)
                .extracting("statusCode").isEqualTo(HttpStatus.NOT_FOUND);
    }

    @Test
    void unauthorizedCallerCannotReadRoomsOrBuyerDetails() {
        caller = new NguoiDung();
        caller.setId(2L);
        caller.setRole(NguoiDung.ROLE_USER);
        assertThatThrownBy(() -> service.layPhongChatTheoSanPham(10L))
                .isInstanceOf(ResponseStatusException.class)
                .extracting("statusCode").isEqualTo(HttpStatus.FORBIDDEN);
        verifyNoInteractions(rooms, users);
    }
}
