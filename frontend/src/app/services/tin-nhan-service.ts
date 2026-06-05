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

  guiTinNhanText(
    phongChatId: number,
    nguoiGuiId: number,
    noiDung: string
  ): Observable<TinNhan> {
    return this.httpService.post<TinNhan>('tin-nhan', {
      phongChatId,
      nguoiGuiId,
      loaiTinNhan: 'TEXT',
      noiDung,
    });
  }

  guiTinNhanViTri(
    phongChatId: number,
    nguoiGuiId: number,
    viDo: number,
    kinhDo: number
  ): Observable<TinNhan> {
    return this.httpService.post<TinNhan>('tin-nhan', {
      phongChatId,
      nguoiGuiId,
      loaiTinNhan: 'LOCATION',
      noiDung: 'Vi tri cua toi',
      viDo,
      kinhDo,
    });
  }
}
