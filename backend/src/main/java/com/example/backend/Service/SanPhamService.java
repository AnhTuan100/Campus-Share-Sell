package com.example.backend.Service;

import com.example.backend.Model.SanPham;
import com.example.backend.Repository.SanPhamRepository;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.data.domain.PageRequest;
import org.springframework.http.ResponseEntity;
import org.springframework.stereotype.Service;

import java.util.List;

@Service
public class SanPhamService {

    @Autowired
    private SanPhamRepository sanPhamRepository;

    public List<SanPham> getAllSanPham() {
        return sanPhamRepository.findAll();
    }

    public SanPham themSanPham(SanPham sanPham) {
        return sanPhamRepository.save(sanPham);
    }

    public List<SanPham> getByDanhMuc(Long id) {
        return sanPhamRepository.findByDanhMucId(id);
    }

    public ResponseEntity<SanPham> getById(Long id) {
        return sanPhamRepository.findById(id)
                .map(ResponseEntity::ok)
                .orElse(ResponseEntity.notFound().build());
    }

    public List<SanPham> searchSanPham(String keyword) {
        return sanPhamRepository.findByTieuDeContainingIgnoreCase(keyword);
    }
}
