package com.example.backend.controller;

import com.example.backend.entity.GiaoDich;
import com.example.backend.service.GiaoDichService;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/giao-dich")
@RequiredArgsConstructor
public class GiaoDichController {

    private final GiaoDichService giaoDichService;

    @PostMapping("/dat-hang/{sanPhamId}")
    public ResponseEntity<GiaoDich> datHang(@PathVariable Long sanPhamId) {
        GiaoDich giaoDich = giaoDichService.taoGiaoDich(sanPhamId);
        return ResponseEntity.ok(giaoDich);
    }
}
