package com.example.backend.Repository;

import com.example.backend.Model.SanPham;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;

@Repository
public interface SanPhamRepository extends JpaRepository<SanPham, Long> {
    List<SanPham> findByDanhMucId(Long danh_muc_id);

    List<SanPham> findByTieuDeContainingIgnoreCase(String keyword);
}
