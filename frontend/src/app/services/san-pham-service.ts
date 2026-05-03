import { Injectable } from '@angular/core';
import { HttpService } from './http-service';
import { Observable } from 'rxjs';
import { SanPham } from '../models/san-pham-model';

@Injectable({
  providedIn: 'root',
})
export class SanPhamService {

  constructor(private httpService: HttpService) { }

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
    return this.httpService.searchSanPham(keyword);
  }
}
