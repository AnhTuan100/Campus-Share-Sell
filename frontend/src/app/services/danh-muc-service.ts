import { Injectable } from '@angular/core';
import { Observable } from 'rxjs';
import { DanhMucSanPham } from '../models/san-pham-model';
import { HttpService } from './http-service';

@Injectable({
  providedIn: 'root',
})
export class DanhMucService {
  constructor(private httpService: HttpService) {}

  getAll(): Observable<DanhMucSanPham[]> {
    return this.httpService.get<DanhMucSanPham[]>('danh-muc');
  }
}
