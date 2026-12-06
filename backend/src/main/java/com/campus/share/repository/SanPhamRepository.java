package com.campus.share.repository;

import com.campus.share.entity.SanPham;
import jakarta.persistence.LockModeType;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;

@Repository
public interface SanPhamRepository extends JpaRepository<SanPham, Long> {
    @EntityGraph(attributePaths = {"nguoiDung", "danhMuc"})
    Page<SanPham> findByTrangThai(String trangThai, Pageable pageable);

    @EntityGraph(attributePaths = {"nguoiDung", "danhMuc"})
    Page<SanPham> findByTieuDeContainingIgnoreCaseAndTrangThai(String keyword, String trangThai, Pageable pageable);

    @EntityGraph(attributePaths = {"nguoiDung", "danhMuc"})
    Page<SanPham> findByNguoiDungId(Long nguoiDungId, Pageable pageable);

    List<SanPham> findByDanhMucIdAndTrangThaiOrderByIdDesc(Long danhMucId, String trangThai);

    List<SanPham> findByTrangThaiOrderByIdDesc(String trangThai);

    List<SanPham> findByTieuDeContainingIgnoreCaseAndTrangThaiOrderByIdDesc(String keyword, String trangThai);

    List<SanPham> findByNguoiDungIdOrderByIdDesc(Long nguoiDungId);

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("SELECT s FROM SanPham s WHERE s.id = :id")
    Optional<SanPham> findByIdForUpdate(@Param("id") Long id);
}
