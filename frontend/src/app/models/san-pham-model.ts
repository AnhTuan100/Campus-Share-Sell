export interface NguoiDungSanPham {
    id: number;
    taiKhoan: string;
    tenNguoiDung: string;
    sdt: string;
    email: string;
    role: string;
}

export interface DanhMucSanPham {
    id: number;
    tenDanhMuc?: string;
}

export interface SanPham {
    id: number;
    tieuDe: string;
    moTa: string;
    gia: number;
    loai: string;
    trangThai: string;
    nguoiDung: NguoiDungSanPham | null;
    danhMuc: DanhMucSanPham | null;
    hinhAnh: string;
}
