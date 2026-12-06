package com.campus.share.dto;

import lombok.AllArgsConstructor;
import lombok.Getter;
import lombok.Setter;
import com.fasterxml.jackson.annotation.JsonIgnore;

@Getter
@Setter
@AllArgsConstructor
public class LoginResponse {
    @JsonIgnore
    private String token;
    private String role;
    private Long id;
    private String taiKhoan;
    private String tenNguoiDung;
    private long expiresAt;
}
