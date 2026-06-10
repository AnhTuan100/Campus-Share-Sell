import { Injectable } from '@angular/core';
import { Observable } from 'rxjs';
import { TinNhan } from '../models/chat-model';
import { HttpService } from './http-service';

@Injectable({
  providedIn: 'root',
})
export class TinNhanService {
  constructor(private httpService: HttpService) {}

  layTheoPhongChat(phongChatId: number): Observable<TinNhan[]> {
    return this.httpService.get<TinNhan[]>(`tin-nhan/phong-chat/${phongChatId}`);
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
