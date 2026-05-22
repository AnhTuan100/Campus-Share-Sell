package com.example.backend.controller;

import com.example.backend.entity.GiaoDich;
import com.example.backend.service.GiaoDichService;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/giao-dich")
@RequiredArgsConstructor
public class GiaoDichController {

    private final GiaoDichService giaoDichService;

    @PostMapping("/dat-hang/{sanPhamId}")
    public ResponseEntity<GiaoDich> datHang(@PathVariable Long sanPhamId) {
        return ResponseEntity.ok(giaoDichService.taoGiaoDich(sanPhamId));
    }

    @GetMapping("/cua-toi")
    public List<GiaoDich> giaoDichCuaToi() {
        return giaoDichService.layGiaoDichCuaToi();
    }

    @GetMapping("/ban-ra")
    public List<GiaoDich> giaoDichBanRa() {
        return giaoDichService.layGiaoDichBanRa();
    }

    @PostMapping("/ket-thuc/{giaoDichId}")
    public ResponseEntity<GiaoDich> ketThuc(@PathVariable Long giaoDichId) {
        return ResponseEntity.ok(giaoDichService.ketThucGiaoDich(giaoDichId));
    }
}
