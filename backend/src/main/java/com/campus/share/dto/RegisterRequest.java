package com.campus.share.dto;

import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import jakarta.validation.constraints.Pattern;
import lombok.Getter;
import lombok.Setter;

@Getter
@Setter
public class RegisterRequest {
    @NotBlank(message = "Tài khoản không được để trống")
    @Size(min = 3, max = 40, message = "Tài khoản phải từ 3 đến 40 ký tự")
    private String taiKhoan;

    @NotBlank(message = "Mật khẩu không được để trống")
    @Size(min = 6, message = "Mật khẩu phải có ít nhất 6 ký tự")
    private String matKhau;

    @NotBlank(message = "Tên người dùng không được để trống")
    @Size(max = 255, message = "Họ tên tối đa 255 ký tự")
    private String tenNguoiDung;

    @NotBlank(message = "Số điện thoại không được để trống")
    @Pattern(regexp = "^[+]?[0-9]{9,15}$", message = "Số điện thoại cần 9 đến 15 chữ số")
    private String sdt;

    @NotBlank(message = "Email không được để trống")
    @Email(message = "Email không hợp lệ")
    @Size(max = 30, message = "Email tối đa 30 ký tự")
    private String email;

}
