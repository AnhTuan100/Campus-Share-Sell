package com.example.backend.entity;

import com.fasterxml.jackson.annotation.JsonIgnore;
import jakarta.persistence.*;
import lombok.AllArgsConstructor;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

@Entity
@Table(name = "nguoi_dung")
@AllArgsConstructor
@NoArgsConstructor
@Getter
@Setter
public class NguoiDung {
    public static final String ROLE_USER = "USER";
    public static final String ROLE_ADMIN = "ADMIN";

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "tai_khoan", nullable = false, unique = true, length = 40)
    private String taiKhoan;

    @JsonIgnore
    @Column(name = "mat_khau", length = 255, nullable = false)
    private String matKhau;

    @Column(name = "ten_nguoi_dung", nullable = false)
    private String tenNguoiDung;

    @Column(length = 20, nullable = false)
    private String sdt;

    @Column(length = 30, nullable = false, unique = true)
    private String email;

    @Column(nullable = false, length = 20)
    private String role;
}
