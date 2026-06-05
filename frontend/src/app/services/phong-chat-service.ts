import { Injectable } from '@angular/core';
import { Observable } from 'rxjs';
import { PhongChat, PhongChatNguoiMua, TaoPhongChatRequest } from '../models/chat-model';
import { HttpService } from './http-service';

@Injectable({
  providedIn: 'root',
})
export class PhongChatService {
  constructor(private httpService: HttpService) {}

  taoHoacLayPhongChat(payload: TaoPhongChatRequest): Observable<PhongChat> {
    return this.httpService.post<PhongChat>('phong-chat', payload);
  }

  layTheoSanPham(sanPhamId: number): Observable<PhongChatNguoiMua[]> {
    return this.httpService.get<PhongChatNguoiMua[]>(`phong-chat/san-pham/${sanPhamId}`);
  }
}
