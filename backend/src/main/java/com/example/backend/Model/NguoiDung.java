package com.example.backend.Model;

import jakarta.persistence.*;
import lombok.AllArgsConstructor;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

@Entity
@Table(name = "nguoi_dung")
@AllArgsConstructor
@NoArgsConstructor
@Getter @Setter
public class NguoiDung {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(length = 20, nullable = false, unique = true)
    private String tenDangNhap;

    @Column(length = 40, nullable = false)
    private String matKhau;

    @Column(name = "tennguoidung", nullable = false)
    private String tenNguoiDung;

    @Column(length = 20, nullable = false)
    private String sdt;

    @Column(length = 30, nullable = false)
    private String email;
}
