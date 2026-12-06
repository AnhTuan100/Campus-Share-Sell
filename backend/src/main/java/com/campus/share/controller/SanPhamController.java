package com.campus.share.controller;

import com.campus.share.entity.SanPham;
import com.campus.share.dto.SanPhamRequest;
import com.campus.share.dto.SanPhamResponse;
import com.campus.share.dto.SanPhamPageResponse;
import com.campus.share.service.SanPhamService;
import lombok.RequiredArgsConstructor;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;

import java.util.List;

@RestController
@RequestMapping("/api/san-pham")
@RequiredArgsConstructor
public class SanPhamController {

    private final SanPhamService sanPhamService;

    @GetMapping
    public List<SanPhamResponse> getAllSanPham() {
        return sanPhamService.getAllSanPham().stream().map(SanPhamResponse::from).toList();
    }

    @GetMapping("/page")
    public SanPhamPageResponse getPage(
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "12") int size,
            @RequestParam(required = false) String keyword
    ) {
        return sanPhamService.getPage(page, size, keyword);
    }

    @GetMapping("/my-posts/page")
    public SanPhamPageResponse getMyPostsPage(
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "12") int size
    ) {
        return sanPhamService.getMyPostsPage(page, size);
    }

    @PostMapping(consumes = MediaType.APPLICATION_JSON_VALUE)
    public ResponseEntity<SanPhamResponse> themSanPham(@RequestBody SanPhamRequest sanPham) {
        SanPham sanPhamMoi = sanPhamService.themSanPham(sanPham.toEntity());
        return ResponseEntity.ok(SanPhamResponse.from(sanPhamMoi));
    }

    @PostMapping(consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    public ResponseEntity<SanPhamResponse> themSanPhamCoAnh(
            @RequestPart("sanPham") SanPhamRequest sanPham,
            @RequestPart("anh") MultipartFile anh
    ) {
        SanPham sanPhamMoi = sanPhamService.themSanPhamCoAnh(sanPham.toEntity(), anh);
        return ResponseEntity.ok(SanPhamResponse.from(sanPhamMoi));
    }

    @PutMapping(value = "/{id}", consumes = MediaType.APPLICATION_JSON_VALUE)
    public ResponseEntity<SanPhamResponse> capNhatSanPham(
            @PathVariable Long id,
            @RequestBody SanPhamRequest sanPham
    ) {
        SanPham sanPhamDaCapNhat = sanPhamService.capNhatSanPham(id, sanPham.toEntity());
        return ResponseEntity.ok(SanPhamResponse.from(sanPhamDaCapNhat));
    }

    @PutMapping(value = "/{id}", consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    public ResponseEntity<SanPhamResponse> capNhatSanPhamCoAnh(
            @PathVariable Long id,
            @RequestPart("sanPham") SanPhamRequest sanPham,
            @RequestPart(value = "anh", required = false) MultipartFile anh
    ) {
        SanPham sanPhamDaCapNhat = sanPhamService.capNhatSanPhamCoAnh(id, sanPham.toEntity(), anh);
        return ResponseEntity.ok(SanPhamResponse.from(sanPhamDaCapNhat));
    }

    @DeleteMapping("/{id}")
    public ResponseEntity<Void> xoaSanPham(@PathVariable Long id) {
        sanPhamService.xoaSanPham(id);
        return ResponseEntity.noContent().build();
    }

    @GetMapping("/danh-muc/{id}")
    public List<SanPhamResponse> getByDanhMuc(@PathVariable Long id) {
        return sanPhamService.getByDanhMuc(id).stream().map(SanPhamResponse::from).toList();
    }

    @GetMapping("/{id}")
    public ResponseEntity<SanPhamResponse> getById(@PathVariable Long id) {
        SanPham sanPham = sanPhamService.getById(id);
        return ResponseEntity.ok(SanPhamResponse.from(sanPham));
    }

    @GetMapping("/search")
    public List<SanPhamResponse> searchSanPham(@RequestParam String keyword) {
        return sanPhamService.searchSanPham(keyword).stream().map(SanPhamResponse::from).toList();
    }

    @GetMapping("/my-posts")
    public List<SanPhamResponse> getMyPosts() {
        return sanPhamService.getMyPosts().stream().map(SanPhamResponse::from).toList();
    }

}
