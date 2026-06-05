package com.campus.share.controller;

import com.campus.share.dto.GuiTinNhanRequest;
import com.campus.share.entity.TinNhan;
import com.campus.share.service.TinNhanService;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/tin-nhan")
@RequiredArgsConstructor
public class TinNhanController {

    private final TinNhanService tinNhanService;

    @PostMapping
    public ResponseEntity<TinNhan> guiTinNhan(@RequestBody GuiTinNhanRequest request) {
        return ResponseEntity.ok(tinNhanService.guiTinNhan(request));
    }

    @GetMapping("/phong-chat/{phongChatId}")
    public ResponseEntity<List<TinNhan>> layTinNhanTheoPhongChat(
            @PathVariable Long phongChatId
    ) {
        return ResponseEntity.ok(tinNhanService.layTinNhanTheoPhongChat(phongChatId));
    }
}
