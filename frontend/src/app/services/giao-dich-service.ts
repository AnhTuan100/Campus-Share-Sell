import { Injectable } from '@angular/core';
import { Observable } from 'rxjs';
import { GiaoDich } from '../models/giao-dich-model';
import { HttpService } from './http-service';

@Injectable({
  providedIn: 'root',
})
export class GiaoDichService {
  constructor(private httpService: HttpService) {}

  datHang(sanPhamId: number): Observable<GiaoDich> {
    return this.httpService.post<GiaoDich>(`giao-dich/dat-hang/${sanPhamId}`, {});
  }

  getCuaToi(): Observable<GiaoDich[]> {
    return this.httpService.get<GiaoDich[]>('giao-dich/cua-toi');
  }

  getBanRa(): Observable<GiaoDich[]> {
    return this.httpService.get<GiaoDich[]>('giao-dich/ban-ra');
  }

  ketThuc(giaoDichId: number): Observable<GiaoDich> {
    return this.httpService.post<GiaoDich>(`giao-dich/ket-thuc/${giaoDichId}`, {});
  }
}
