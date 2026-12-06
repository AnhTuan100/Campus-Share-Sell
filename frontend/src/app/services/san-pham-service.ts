import { Injectable } from '@angular/core';
import { Observable } from 'rxjs';
import { DanhMucSanPham, SanPham, SanPhamPage } from '../models/san-pham-model';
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

  getPage(page = 0, size = 12, keyword = ''): Observable<SanPhamPage> {
    const search = keyword.trim();
    const query = search ? `&keyword=${encodeURIComponent(search)}` : '';
    return this.httpService.get<SanPhamPage>(`san-pham/page?page=${page}&size=${size}${query}`);
  }

  getMyPostsPage(page = 0, size = 12): Observable<SanPhamPage> {
    return this.httpService.get<SanPhamPage>(`san-pham/my-posts/page?page=${page}&size=${size}`);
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

  createWithImage(payload: SanPhamPayload, anh: File): Observable<SanPham> {
    return this.httpService.postFormData<SanPham>('san-pham', this.toFormData(payload, anh));
  }

  update(id: number, payload: SanPhamPayload): Observable<SanPham> {
    return this.httpService.put<SanPham>(`san-pham/${id}`, payload);
  }

  updateWithImage(id: number, payload: SanPhamPayload, anh?: File | null): Observable<SanPham> {
    return this.httpService.putFormData<SanPham>(`san-pham/${id}`, this.toFormData(payload, anh));
  }

  delete(id: number): Observable<void> {
    return this.httpService.delete<void>(`san-pham/${id}`);
  }

  getMyPosts(): Observable<SanPham[]> {
    return this.httpService.get<SanPham[]>('san-pham/my-posts');
  }

  private toFormData(payload: SanPhamPayload, anh?: File | null): FormData {
    const formData = new FormData();
    formData.append(
      'sanPham',
      new Blob([JSON.stringify(payload)], { type: 'application/json' })
    );

    if (anh) {
      formData.append('anh', anh);
    }

    return formData;
  }
}
