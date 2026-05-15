package com.example.backend.controller;

import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/user")
@CrossOrigin(origins = "http://localhost:4200")
public class UserController {

    @GetMapping("/profile")
    public String profile() {
        return "Truy cập trang USER";
    }
}