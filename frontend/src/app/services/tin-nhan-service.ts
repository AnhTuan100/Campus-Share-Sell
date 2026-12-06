import { Injectable } from '@angular/core';
import { Observable } from 'rxjs';
import { TinNhan, TinNhanPage, TinNhanCursor } from '../models/chat-model';
import { HttpService } from './http-service';

@Injectable({
  providedIn: 'root',
})
export class TinNhanService {
  constructor(private httpService: HttpService) {}

  layTheoPhongChat(phongChatId: number): Observable<TinNhan[]> {
    return this.httpService.get<TinNhan[]>(`tin-nhan/phong-chat/${phongChatId}`);
  }
  layTrang(phongChatId: number, cursor: TinNhanCursor = {}): Observable<TinNhanPage> {
    const query = new URLSearchParams({ size: String(cursor.size ?? 50) });
    if (cursor.beforeId !== undefined) query.set('beforeId', String(cursor.beforeId));
    if (cursor.afterId !== undefined) query.set('afterId', String(cursor.afterId));
    return this.httpService.get<TinNhanPage>(`tin-nhan/phong-chat/${phongChatId}/page?${query}`);
  }

  guiTinNhanText(phongChatId: number, noiDung: string): Observable<TinNhan> {
    return this.httpService.post<TinNhan>('tin-nhan', {
      phongChatId,
      loaiTinNhan: 'TEXT',
      noiDung,
    });
  }

  guiTinNhanViTri(
    phongChatId: number,
    viDo: number,
    kinhDo: number,
    noiDung = 'Vị trí của tôi'
  ): Observable<TinNhan> {
    return this.httpService.post<TinNhan>('tin-nhan', {
      phongChatId,
      loaiTinNhan: 'LOCATION',
      noiDung,
      viDo,
      kinhDo,
    });
  }
}
