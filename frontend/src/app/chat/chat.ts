import { CommonModule } from '@angular/common';
import { Component, OnInit } from '@angular/core';
import { FormsModule } from '@angular/forms';
import { ActivatedRoute, RouterLink } from '@angular/router';
import { TinNhan } from '../models/chat-model';
import { AuthService } from '../services/auth-service';
import { TinNhanService } from '../services/tin-nhan-service';

@Component({
  selector: 'app-chat',
  imports: [CommonModule, FormsModule, RouterLink],
  templateUrl: './chat.html',
  styleUrl: './chat.css',
})
export class Chat implements OnInit {
  phongChatId: number | null = null;
  nguoiDungId: number | null = null;
  danhSachTinNhan: TinNhan[] = [];
  noiDungMoi = '';
  isLoading = false;
  isSending = false;
  errorMessage = '';

  constructor(
    private route: ActivatedRoute,
    private tinNhanService: TinNhanService,
    private authService: AuthService
  ) {}

  ngOnInit(): void {
    this.nguoiDungId = this.authService.getUserId();
    this.route.paramMap.subscribe((params) => {
      const id = Number(params.get('phongChatId'));
      if (!id || Number.isNaN(id)) {
        this.errorMessage = 'Phong chat khong hop le';
        return;
      }

      this.phongChatId = id;
      this.taiTinNhan();
    });
  }

  taiTinNhan(): void {
    if (!this.phongChatId) {
      return;
    }

    this.isLoading = true;
    this.errorMessage = '';

    this.tinNhanService.layTheoPhongChat(this.phongChatId).subscribe({
      next: (tinNhan) => {
        this.danhSachTinNhan = tinNhan;
        this.isLoading = false;
      },
      error: (err) => {
        this.isLoading = false;
        this.errorMessage = err?.message ?? 'Khong tai duoc tin nhan';
      },
    });
  }

  guiTinNhan(): void {
    const noiDung = this.noiDungMoi.trim();
    if (!noiDung || !this.phongChatId || !this.nguoiDungId || this.isSending) {
      return;
    }

    this.isSending = true;
    this.errorMessage = '';

    this.tinNhanService
      .guiTinNhanText(this.phongChatId, this.nguoiDungId, noiDung)
      .subscribe({
        next: (tinNhan) => {
          this.danhSachTinNhan = [...this.danhSachTinNhan, tinNhan];
          this.noiDungMoi = '';
          this.isSending = false;
        },
        error: (err) => {
          this.isSending = false;
          this.errorMessage = err?.message ?? 'Gui tin nhan that bai';
        },
      });
  }

  guiViTri(): void {
    if (!this.phongChatId || !this.nguoiDungId || this.isSending) {
      return;
    }

    if (typeof navigator === 'undefined' || !navigator.geolocation) {
      this.errorMessage = 'Trinh duyet khong ho tro gui vi tri';
      return;
    }

    this.isSending = true;
    this.errorMessage = '';

    navigator.geolocation.getCurrentPosition(
      (position) => {
        this.tinNhanService
          .guiTinNhanViTri(
            this.phongChatId as number,
            this.nguoiDungId as number,
            position.coords.latitude,
            position.coords.longitude
          )
          .subscribe({
            next: (tinNhan) => {
              this.danhSachTinNhan = [...this.danhSachTinNhan, tinNhan];
              this.isSending = false;
            },
            error: (err) => {
              this.isSending = false;
              this.errorMessage = err?.message ?? 'Gui vi tri that bai';
            },
          });
      },
      () => {
        this.isSending = false;
        this.errorMessage = 'Khong lay duoc vi tri hien tai';
      }
    );
  }

  laTinNhanCuaToi(tinNhan: TinNhan): boolean {
    return this.nguoiDungId !== null && tinNhan.nguoiGuiId === this.nguoiDungId;
  }

  googleMapsUrl(tinNhan: TinNhan): string {
    return `https://www.google.com/maps?q=${tinNhan.viDo},${tinNhan.kinhDo}`;
  }
}
