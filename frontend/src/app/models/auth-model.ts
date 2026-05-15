export interface LoginRequest {
  taiKhoan: string;
  matKhau: string;
}

export interface RegisterRequest {
  taiKhoan: string;
  matKhau: string;
  tenNguoiDung: string;
  sdt: string;
  email: string;
}

export interface LoginResponse {
  token: string;
  role: string;
  id: number;
  taiKhoan: string;
  tenNguoiDung: string;
}
