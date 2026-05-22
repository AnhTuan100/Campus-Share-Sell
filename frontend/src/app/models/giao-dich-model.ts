import { DanhMucSanPham, NguoiDungSanPham } from './san-pham-model';

export interface SanPhamTrongGiaoDich {
  id: number;
  tieuDe: string;
  loai?: string;
  trangThai?: string;
  gia?: number;
  hinhAnh?: string;
  danhMuc?: DanhMucSanPham | null;
  nguoiDung?: NguoiDungSanPham | null;
}

export interface GiaoDich {
  id: number;
  sanPham: SanPhamTrongGiaoDich;
  nguoiMua?: NguoiDungSanPham;
  ngayBatDau?: string;
  ngayKetThuc?: string;
  tongTien: number;
  trangThaiThanhToan?: string;
  trangThai: string;
}
