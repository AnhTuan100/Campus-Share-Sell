package com.campus.share.controller;

import com.campus.share.dto.GuiTinNhanRequest;
import com.campus.share.entity.TinNhan;
import com.campus.share.service.TinNhanService;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import com.campus.share.dto.TinNhanResponse;
import com.campus.share.dto.TinNhanPageResponse;
import org.springframework.http.CacheControl;

@RestController
@RequestMapping("/api/tin-nhan")
@RequiredArgsConstructor
public class TinNhanController {

    private final TinNhanService tinNhanService;

    @PostMapping
    public ResponseEntity<TinNhanResponse> guiTinNhan(@RequestBody GuiTinNhanRequest request) {
        return ResponseEntity.ok().cacheControl(CacheControl.noStore()).body(TinNhanResponse.from(tinNhanService.guiTinNhan(request)));
    }

    @GetMapping("/phong-chat/{phongChatId}")
    public ResponseEntity<List<TinNhanResponse>> layTinNhanTheoPhongChat(
            @PathVariable Long phongChatId
    ) {
        return ResponseEntity.ok().cacheControl(CacheControl.noStore()).header("X-Chat-History-Limit", "50")
                .header("Link", "</api/tin-nhan/phong-chat/" + phongChatId + "/page>; rel=\"alternate\"")
                .body(tinNhanService.layTinNhanTheoPhongChat(phongChatId));
    }
    @GetMapping("/phong-chat/{phongChatId}/page")
    public ResponseEntity<TinNhanPageResponse> layTrang(@PathVariable Long phongChatId,
            @RequestParam(defaultValue = "50") int size, @RequestParam(required = false) Long beforeId,
            @RequestParam(required = false) Long afterId) {
        return ResponseEntity.ok().cacheControl(CacheControl.noStore())
                .body(tinNhanService.layTrang(phongChatId, size, beforeId, afterId));
    }
}
