package com.campus.share.repository;

import com.campus.share.entity.GiaoDich;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;

@Repository
public interface GiaoDichRepository extends JpaRepository<GiaoDich, Long> {
    boolean existsBySanPham_Id(Long sanPhamId);

    List<GiaoDich> findByNguoiMuaIdOrderByIdDesc(Long nguoiMuaId);

    List<GiaoDich> findBySanPham_NguoiDung_IdOrderByIdDesc(Long nguoiBanId);

    boolean existsBySanPham_IdAndTrangThai(Long sanPhamId, String trangThai);

    Optional<GiaoDich> findFirstBySanPham_IdAndTrangThaiOrderByIdDesc(Long sanPhamId, String trangThai);
}
