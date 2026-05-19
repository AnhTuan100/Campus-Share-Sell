import { Injectable } from '@angular/core';
import { Observable } from 'rxjs';
import { HttpService } from './http-service';

@Injectable({
  providedIn: 'root',
})
export class GiaoDichService {
  constructor(private httpService: HttpService) {}

  datHang(sanPhamId: number): Observable<any> {
    return this.httpService.post(`giao-dich/dat-hang/${sanPhamId}`, {});
  }
}
