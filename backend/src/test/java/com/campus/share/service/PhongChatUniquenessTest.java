package com.campus.share.service;

import com.campus.share.dto.TaoPhongChatRequest;
import com.campus.share.entity.*;
import com.campus.share.repository.*;
import org.junit.jupiter.api.Test;
import org.springframework.web.server.ResponseStatusException;
import java.util.Optional;
import static org.assertj.core.api.Assertions.*;
import static org.mockito.Mockito.*;

class PhongChatUniquenessTest {
    private final PhongChatRepository rooms = mock(PhongChatRepository.class);
    private final SanPhamRepository products = mock(SanPhamRepository.class);
    private final NguoiDungRepository users = mock(NguoiDungRepository.class);
    private final NguoiDung buyer = new NguoiDung();
    private final PhongChatService service = new PhongChatService(rooms, products, users,
            new UserService(users) {
                @Override public NguoiDung getAuthenticatedUser() { buyer.setId(30L); return buyer; }
            });

    @Test void reusesExistingRoomAfterLockingProduct() {
        NguoiDung seller = new NguoiDung(); seller.setId(20L);
        SanPham product = new SanPham(); product.setNguoiDung(seller);
        PhongChat existing = new PhongChat(); existing.setId(88L);
        when(products.findByIdForUpdate(10L)).thenReturn(Optional.of(product));
        when(rooms.findBySanPhamIdAndNguoiMuaIdAndNguoiBanId(10L, 30L, 20L)).thenReturn(Optional.of(existing));
        TaoPhongChatRequest request = new TaoPhongChatRequest(); request.setSanPhamId(10L);
        assertThat(service.taoHoacLayPhongChat(request)).isSameAs(existing);
        var order = inOrder(products, rooms);
        order.verify(products).findByIdForUpdate(10L);
        order.verify(rooms).findBySanPhamIdAndNguoiMuaIdAndNguoiBanId(10L, 30L, 20L);
        verify(rooms, never()).save(any());
    }

    @Test void rejectsInvalidProductIdsBeforeDatabaseAccess() {
        for (Long id : new Long[]{null, 0L, -1L}) {
            TaoPhongChatRequest request = new TaoPhongChatRequest(); request.setSanPhamId(id);
            assertThatThrownBy(() -> service.taoHoacLayPhongChat(request))
                    .isInstanceOf(ResponseStatusException.class);
        }
        assertThatThrownBy(() -> service.taoHoacLayPhongChat(null)).isInstanceOf(ResponseStatusException.class);
        verifyNoInteractions(products, rooms);
    }

    @Test void rejectsChatWithOwnProduct() {
        SanPham product = new SanPham(); product.setNguoiDung(buyer);
        when(products.findByIdForUpdate(10L)).thenReturn(Optional.of(product));
        TaoPhongChatRequest request = new TaoPhongChatRequest(); request.setSanPhamId(10L);
        assertThatThrownBy(() -> service.taoHoacLayPhongChat(request)).isInstanceOf(ResponseStatusException.class);
        verifyNoInteractions(rooms);
    }
}
