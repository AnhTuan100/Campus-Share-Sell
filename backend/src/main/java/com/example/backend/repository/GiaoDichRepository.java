package com.example.backend.repository;

import com.example.backend.entity.GiaoDich;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;

@Repository
public interface GiaoDichRepository extends JpaRepository<GiaoDich, Long> {
    List<GiaoDich> findByNguoiMuaIdOrderByIdDesc(Long nguoiMuaId);

    List<GiaoDich> findBySanPham_NguoiDung_IdOrderByIdDesc(Long nguoiBanId);

    boolean existsBySanPham_IdAndTrangThai(Long sanPhamId, String trangThai);
}
