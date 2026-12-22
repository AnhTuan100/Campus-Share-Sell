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
    nguoiDung: Pick<NguoiDungSanPham, 'id' | 'tenNguoiDung'> | null;
    danhMuc: DanhMucSanPham | null;
    hinhAnh: string;
}

export interface SanPhamListItem extends Omit<SanPham, 'nguoiDung' | 'moTa'> {
    moTa: string | null;
    nguoiDung: Pick<NguoiDungSanPham, 'id' | 'tenNguoiDung'> | null;
}

export interface SanPhamPage {
    items: SanPhamListItem[];
    page: number;
    size: number;
    totalItems: number;
    totalPages: number;
}
