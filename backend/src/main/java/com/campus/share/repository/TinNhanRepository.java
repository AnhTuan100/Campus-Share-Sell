package com.campus.share.repository;

import com.campus.share.entity.TinNhan;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface TinNhanRepository extends JpaRepository<TinNhan, Long> {

    List<TinNhan> findByPhongChatIdOrderByThoiGianGuiAsc(Long phongChatId);
}
