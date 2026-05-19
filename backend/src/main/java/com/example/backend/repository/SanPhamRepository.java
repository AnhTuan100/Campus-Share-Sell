package com.example.backend.repository;

import com.example.backend.entity.SanPham;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;

@Repository
public interface SanPhamRepository extends JpaRepository<SanPham, Long> {
    List<SanPham> findByDanhMucId(Long danh_muc_id);

    List<SanPham> findByTieuDeContainingIgnoreCase(String keyword);

    List<SanPham> findByNguoiDungIdOrderByIdDesc(Long nguoiDungId);
}
