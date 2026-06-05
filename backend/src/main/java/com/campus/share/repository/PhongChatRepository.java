package com.campus.share.repository;

import com.campus.share.entity.PhongChat;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;

public interface PhongChatRepository extends JpaRepository<PhongChat, Long> {

    Optional<PhongChat> findBySanPhamIdAndNguoiMuaIdAndNguoiBanId(
            Long sanPhamId,
            Long nguoiMuaId,
            Long nguoiBanId
    );

    List<PhongChat> findBySanPhamId(Long sanPhamId);
}
