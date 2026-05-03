package com.example.backend.Controller;

import com.example.backend.Model.SanPham;
import com.example.backend.Service.SanPhamService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/san-pham")
@CrossOrigin(origins = "http://localhost:4200")
public class SanPhamController {

    @Autowired
    private SanPhamService sanPhamService;

    @GetMapping
    public List<SanPham> getAllSanPham() {
        return sanPhamService.getAllSanPham();
    }

    @PostMapping
    public ResponseEntity<SanPham> themSanPham(@RequestBody SanPham sanPham) {
        SanPham sanPhamMoi = sanPhamService.themSanPham(sanPham);
        return ResponseEntity.ok(sanPhamMoi);
    }

    @GetMapping("/danh-muc/{id}")
    public List<SanPham> getByDanhMuc(@PathVariable Long id) {
        return sanPhamService.getByDanhMuc(id);
    }

    @GetMapping("/{id}")
    public ResponseEntity<SanPham> getById(@PathVariable Long id) {
        return sanPhamService.getById(id);
    }

    @GetMapping("/search")
    public List<SanPham> searchSanPham(@RequestParam String keyword) {
        return sanPhamService.searchSanPham(keyword);
    }

}
