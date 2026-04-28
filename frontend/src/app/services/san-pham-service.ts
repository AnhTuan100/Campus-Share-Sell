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
    return this.httpService.getAllSanPham('san-pham');
  }
}
