export type LoaiTinNhan = 'TEXT' | 'LOCATION';

export interface PhongChat {
  id: number;
  sanPhamId: number;
  nguoiMuaId: number;
  nguoiBanId: number;
  thoiGianTao?: string;
}

export interface PhongChatNguoiMua extends PhongChat {
  tenNguoiMua: string;
  emailNguoiMua: string;
  sdtNguoiMua: string;
}

export interface TaoPhongChatRequest {
  sanPhamId: number;
}

export interface TinNhan {
  id: number;
  phongChatId: number;
  nguoiGuiId: number;
  loaiTinNhan: LoaiTinNhan;
  noiDung?: string | null;
  viDo?: number | null;
  kinhDo?: number | null;
  thoiGianGui?: string;
}

export interface TinNhanPage {
  items: TinNhan[];
  hasMore: boolean;
  oldestId: number | null;
  newestId: number | null;
}

export interface TinNhanCursor { beforeId?: number; afterId?: number; size?: number; }
