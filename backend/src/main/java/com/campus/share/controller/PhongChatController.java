package com.campus.share.controller;

import com.campus.share.dto.PhongChatNguoiMuaResponse;
import com.campus.share.dto.TaoPhongChatRequest;
import com.campus.share.entity.PhongChat;
import com.campus.share.service.PhongChatService;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@RestController
@RequestMapping("/api/phong-chat")
@RequiredArgsConstructor
public class PhongChatController {

    private final PhongChatService phongChatService;

    @PostMapping
    public ResponseEntity<PhongChat> taoHoacLayPhongChat(
            @RequestBody TaoPhongChatRequest request
    ) {
        PhongChat phongChat = phongChatService.taoHoacLayPhongChat(request);
        return ResponseEntity.ok(phongChat);
    }

    @GetMapping("/san-pham/{sanPhamId}")
    public ResponseEntity<List<PhongChatNguoiMuaResponse>> layPhongChatTheoSanPham(
            @PathVariable Long sanPhamId
    ) {
        return ResponseEntity.ok(phongChatService.layPhongChatTheoSanPham(sanPhamId));
    }
}
