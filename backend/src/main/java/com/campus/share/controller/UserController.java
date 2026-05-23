package com.campus.share.controller;

import com.campus.share.entity.NguoiDung;
import com.campus.share.service.UserService;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/user")
@RequiredArgsConstructor
public class UserController {

    private final UserService userService;

    @GetMapping("/profile")
    public ResponseEntity<NguoiDung> profile() {
        return ResponseEntity.ok(userService.getCurrentUserProfile());
    }

    @PutMapping("/profile")
    public ResponseEntity<NguoiDung> updateProfile(@RequestBody NguoiDung request) {
        return ResponseEntity.ok(userService.updateProfile(request));
    }
}