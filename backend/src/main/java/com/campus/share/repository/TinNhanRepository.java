package com.campus.share.repository;

import com.campus.share.entity.TinNhan;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import org.springframework.data.domain.Pageable;

public interface TinNhanRepository extends JpaRepository<TinNhan, Long> {

    List<TinNhan> findByPhongChatIdOrderByThoiGianGuiAsc(Long phongChatId);
    List<TinNhan> findByPhongChatIdOrderByIdDesc(Long roomId, Pageable limit);
    List<TinNhan> findByPhongChatIdAndIdLessThanOrderByIdDesc(Long roomId, Long beforeId, Pageable limit);
    List<TinNhan> findByPhongChatIdAndIdGreaterThanOrderByIdAsc(Long roomId, Long afterId, Pageable limit);
}
