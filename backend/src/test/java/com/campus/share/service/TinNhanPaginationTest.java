package com.campus.share.service;

import com.campus.share.entity.*;
import com.campus.share.repository.*;
import org.junit.jupiter.api.Test;
import org.springframework.data.domain.PageRequest;
import org.springframework.web.server.ResponseStatusException;
import java.util.*;
import static org.assertj.core.api.Assertions.*;
import static org.mockito.Mockito.*;

class TinNhanPaginationTest {
    private final TinNhanRepository messages = mock(TinNhanRepository.class);
    private final PhongChatRepository rooms = mock(PhongChatRepository.class);
    private final NguoiDung caller = new NguoiDung();
    private final TinNhanService service;
    TinNhanPaginationTest() {
        caller.setId(10L); caller.setRole("USER");
        var room = new PhongChat(); room.setNguoiMuaId(10L); room.setNguoiBanId(20L);
        when(rooms.findById(7L)).thenReturn(Optional.of(room));
        var users = new UserService(mock(NguoiDungRepository.class)) {
            @Override public NguoiDung getAuthenticatedUser() { return caller; }
        };
        service = new TinNhanService(messages, rooms, users);
    }
    private TinNhan message(long id) { var message = new TinNhan(7L, 10L, LoaiTinNhan.TEXT, "Synthetic"); message.setId(id); return message; }
    @Test void latestUsesALimitPlusOneAndReturnsAscendingIdsWithoutCount() {
        when(messages.findByPhongChatIdOrderByIdDesc(7L, PageRequest.of(0, 3)))
                .thenReturn(List.of(message(4), message(3), message(2)));
        var page = service.layTrang(7L, 2, null, null);
        assertThat(page.items()).extracting("id").containsExactly(3L, 4L);
        assertThat(page.hasMore()).isTrue(); assertThat(page.oldestId()).isEqualTo(3L); assertThat(page.newestId()).isEqualTo(4L);
        verify(messages).findByPhongChatIdOrderByIdDesc(7L, PageRequest.of(0, 3));
        verifyNoMoreInteractions(messages);
    }
    @Test void olderAndForwardPagesUseExclusiveCursorAndDirectionalHasMore() {
        when(messages.findByPhongChatIdAndIdLessThanOrderByIdDesc(7L, 5L, PageRequest.of(0, 3)))
                .thenReturn(List.of(message(4), message(3), message(2)));
        when(messages.findByPhongChatIdAndIdGreaterThanOrderByIdAsc(7L, 5L, PageRequest.of(0, 3)))
                .thenReturn(List.of(message(6), message(7), message(8)));
        assertThat(service.layTrang(7L, 2, 5L, null).items()).extracting("id").containsExactly(3L, 4L);
        var forward = service.layTrang(7L, 2, null, 5L);
        assertThat(forward.items()).extracting("id").containsExactly(6L, 7L); assertThat(forward.hasMore()).isTrue();
    }
    @Test void emptyForwardPagePreservesTheCallerCursorByReturningNullBounds() {
        var page = service.layTrang(7L, 50, null, 0L);
        assertThat(page.items()).isEmpty(); assertThat(page.oldestId()).isNull(); assertThat(page.newestId()).isNull();
        verify(messages).findByPhongChatIdAndIdGreaterThanOrderByIdAsc(7L, 0L, PageRequest.of(0, 51));
    }
    @Test void invalidLimitsAndConflictingCursorsNeverQueryMessages() {
        for (int size : new int[]{0, -1, 101}) assertThatThrownBy(() -> service.layTrang(7L, size, null, null)).isInstanceOf(ResponseStatusException.class);
        assertThatThrownBy(() -> service.layTrang(7L, 50, 0L, null)).isInstanceOf(ResponseStatusException.class);
        assertThatThrownBy(() -> service.layTrang(7L, 50, null, -1L)).isInstanceOf(ResponseStatusException.class);
        assertThatThrownBy(() -> service.layTrang(7L, 50, 1L, 1L)).isInstanceOf(ResponseStatusException.class);
        verifyNoInteractions(messages);
    }
    @Test void nonMemberCannotReadAnyPageAndAdminStillCan() {
        caller.setId(99L);
        assertThatThrownBy(() -> service.layTrang(7L, 50, null, 0L)).isInstanceOfSatisfying(ResponseStatusException.class,
                error -> assertThat(error.getStatusCode().value()).isEqualTo(403));
        verifyNoInteractions(messages);
        caller.setRole("ADMIN"); service.layTrang(7L, 50, null, null);
        verify(messages).findByPhongChatIdOrderByIdDesc(7L, PageRequest.of(0, 51));
    }
}
