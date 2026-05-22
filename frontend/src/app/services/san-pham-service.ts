import { Injectable } from '@angular/core';
import { Observable } from 'rxjs';
import { DanhMucSanPham, SanPham } from '../models/san-pham-model';
import { HttpService } from './http-service';

export interface SanPhamPayload {
  tieuDe: string;
  moTa: string;
  gia: number;
  loai: string;
  trangThai: string;
  hinhAnh: string;
  danhMuc: DanhMucSanPham | null;
}

@Injectable({
  providedIn: 'root',
})
export class SanPhamService {
  constructor(private httpService: HttpService) {}

  getAllSanPham(): Observable<SanPham[]> {
    return this.httpService.get<SanPham[]>('san-pham');
  }

  getByDanhMuc(catId: number): Observable<SanPham[]> {
    return this.httpService.get<SanPham[]>(`san-pham/danh-muc/${catId}`);
  }

  getById(id: number): Observable<SanPham> {
    return this.httpService.get<SanPham>(`san-pham/${id}`);
  }

  search(keyword: string): Observable<SanPham[]> {
    return this.httpService.get<SanPham[]>(`san-pham/search?keyword=${encodeURIComponent(keyword)}`);
  }

  create(payload: SanPhamPayload): Observable<SanPham> {
    return this.httpService.post<SanPham>('san-pham', payload);
  }

  update(id: number, payload: SanPhamPayload): Observable<SanPham> {
    return this.httpService.put<SanPham>(`san-pham/${id}`, payload);
  }

  delete(id: number): Observable<void> {
    return this.httpService.delete<void>(`san-pham/${id}`);
  }

  getMyPosts(): Observable<SanPham[]> {
    return this.httpService.get<SanPham[]>('san-pham/my-posts');
  }
}
