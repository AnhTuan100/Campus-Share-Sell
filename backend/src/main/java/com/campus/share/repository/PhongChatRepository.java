package com.campus.share.repository;

import com.campus.share.entity.PhongChat;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import jakarta.persistence.LockModeType;

public interface PhongChatRepository extends JpaRepository<PhongChat, Long> {
    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("select room from PhongChat room where room.id = :id")
    Optional<PhongChat> findLockedById(Long id);

    Optional<PhongChat> findBySanPhamIdAndNguoiMuaIdAndNguoiBanId(
            Long sanPhamId,
            Long nguoiMuaId,
            Long nguoiBanId
    );

    List<PhongChat> findBySanPhamId(Long sanPhamId);
}
