package com.campus.share.dto;

import lombok.AllArgsConstructor;
import lombok.Getter;
import lombok.Setter;

@Getter
@Setter
@AllArgsConstructor
public class LoginResponse {
    private String token;
    private String role;
    private Long id;
    private String taiKhoan;
    private String tenNguoiDung;
}
