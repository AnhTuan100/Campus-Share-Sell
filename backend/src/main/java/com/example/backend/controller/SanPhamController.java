package com.example.backend.controller;

import com.example.backend.entity.SanPham;
import com.example.backend.service.SanPhamService;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/san-pham")
@RequiredArgsConstructor
public class SanPhamController {

    private final SanPhamService sanPhamService;

    @GetMapping
    public List<SanPham> getAllSanPham() {
        return sanPhamService.getAllSanPham();
    }

    @PostMapping
    public ResponseEntity<SanPham> themSanPham(@RequestBody SanPham sanPham) {
        SanPham sanPhamMoi = sanPhamService.themSanPham(sanPham);
        return ResponseEntity.ok(sanPhamMoi);
    }

    @PutMapping("/{id}")
    public ResponseEntity<SanPham> capNhatSanPham(
            @PathVariable Long id,
            @RequestBody SanPham sanPham
    ) {
        SanPham sanPhamDaCapNhat = sanPhamService.capNhatSanPham(id, sanPham);
        return ResponseEntity.ok(sanPhamDaCapNhat);
    }

    @DeleteMapping("/{id}")
    public ResponseEntity<Void> xoaSanPham(@PathVariable Long id) {
        sanPhamService.xoaSanPham(id);
        return ResponseEntity.noContent().build();
    }

    @GetMapping("/danh-muc/{id}")
    public List<SanPham> getByDanhMuc(@PathVariable Long id) {
        return sanPhamService.getByDanhMuc(id);
    }

    @GetMapping("/{id}")
    public ResponseEntity<SanPham> getById(@PathVariable Long id) {
        SanPham sanPham = sanPhamService.getById(id);   
        return ResponseEntity.ok(sanPham);              
    }

    @GetMapping("/search")
    public List<SanPham> searchSanPham(@RequestParam String keyword) {
        return sanPhamService.searchSanPham(keyword);
    }

    @GetMapping("/my-posts")
    public List<SanPham> getMyPosts() {
        return sanPhamService.getMyPosts();
    }

}
