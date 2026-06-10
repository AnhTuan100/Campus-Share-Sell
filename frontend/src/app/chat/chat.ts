import { CommonModule } from '@angular/common';
import { ChangeDetectorRef, Component, OnDestroy, OnInit, signal } from '@angular/core';
import { FormsModule } from '@angular/forms';
import { ActivatedRoute, RouterLink } from '@angular/router';
import { catchError, finalize, of, switchMap, timeout } from 'rxjs';
import { TinNhan } from '../models/chat-model';
import { AuthService } from '../services/auth-service';
import { LocationLookupService } from '../services/location-lookup-service';
import { TinNhanService } from '../services/tin-nhan-service';

@Component({
  selector: 'app-chat',
  imports: [CommonModule, FormsModule, RouterLink],
  templateUrl: './chat.html',
  styleUrl: './chat.css',
})
export class Chat implements OnInit, OnDestroy {
  private readonly refreshMs = 5000;
  private readonly reverseGeocodeTimeoutMs = 2500;
  private readonly browserLocationTimeoutMs = 10000;
  private refreshTimerId: ReturnType<typeof setInterval> | null = null;
  private pendingMessageId = -1;

  phongChatId: number | null = null;
  nguoiDungId: number | null = null;
  danhSachTinNhan = signal<TinNhan[]>([]);
  noiDungMoi = signal('');
  isLoading = signal(false);
  isSendingText = signal(false);
  isSendingLocation = signal(false);
  errorMessage = signal('');

  constructor(
    private route: ActivatedRoute,
    private tinNhanService: TinNhanService,
    private authService: AuthService,
    private locationLookupService: LocationLookupService,
    private changeDetectorRef: ChangeDetectorRef
  ) {}

  ngOnInit(): void {
    this.nguoiDungId = this.authService.getUserId();
    this.route.paramMap.subscribe((params) => {
      const id = Number(params.get('phongChatId'));
      if (!id || Number.isNaN(id)) {
        this.errorMessage.set('Phòng chat không hợp lệ');
        this.stopAutoRefresh();
        return;
      }

      this.phongChatId = id;
      this.taiTinNhan();
      this.startAutoRefresh();
    });
  }

  ngOnDestroy(): void {
    this.stopAutoRefresh();
  }

  taiTinNhan(silent = false, force = false): void {
    if (!this.phongChatId) {
      return;
    }

    if (silent && this.isSendingText() && !force) {
      return;
    }

    if (!silent) {
      this.isLoading.set(true);
      this.errorMessage.set('');
    }

    this.tinNhanService.layTheoPhongChat(this.phongChatId).subscribe({
      next: (tinNhan) => {
        this.danhSachTinNhan.set(tinNhan);
        this.isLoading.set(false);
        this.capNhatGiaoDien();
      },
      error: (err) => {
        this.isLoading.set(false);
        if (!silent) {
          this.errorMessage.set(err?.message ?? 'Không tải được tin nhắn');
        }
        this.capNhatGiaoDien();
      },
    });
  }

  guiTinNhan(): void {
    const noiDung = this.noiDungMoi().trim();
    if (!noiDung || !this.phongChatId || !this.nguoiDungId || this.isSendingText()) {
      return;
    }

    this.isSendingText.set(true);
    this.errorMessage.set('');
    const optimisticMessage: TinNhan = {
      id: this.pendingMessageId--,
      phongChatId: this.phongChatId,
      nguoiGuiId: this.nguoiDungId,
      loaiTinNhan: 'TEXT',
      noiDung,
    };
    this.danhSachTinNhan.update((tinNhan) => [...tinNhan, optimisticMessage]);
    this.noiDungMoi.set('');
    this.capNhatGiaoDien();

    this.tinNhanService
      .guiTinNhanText(this.phongChatId, noiDung)
      .pipe(
        finalize(() => {
          this.isSendingText.set(false);
          this.capNhatGiaoDien();
        })
      )
      .subscribe({
        next: () => {
          this.taiTinNhan(true, true);
        },
        error: (err) => {
          this.danhSachTinNhan.update((tinNhan) =>
            tinNhan.filter((item) => item.id !== optimisticMessage.id)
          );
          this.errorMessage.set(err?.message ?? 'Gửi tin nhắn thất bại');
          this.capNhatGiaoDien();
        },
      });
  }

  guiViTri(): void {
    if (!this.phongChatId || !this.nguoiDungId || this.isSendingLocation()) {
      return;
    }

    this.isSendingLocation.set(true);
    this.errorMessage.set('');

    if (typeof navigator === 'undefined' || !navigator.geolocation) {
      this.hienThiLoiGuiViTri('Trình duyệt không hỗ trợ gửi vị trí.');
      return;
    }

    if (!this.laMoiTruongGuiViTriHopLe()) {
      this.hienThiLoiGuiViTri('Gửi vị trí cần chạy trên HTTPS hoặc localhost.');
      return;
    }

    navigator.geolocation.getCurrentPosition(
      (position) => {
        const viDo = position.coords.latitude;
        const kinhDo = position.coords.longitude;

        this.guiViTriTheoToaDo(viDo, kinhDo, 'Vị trí của tôi');
      },
      (error) => {
        this.xuLyLoiLayViTri(error);
      },
      {
        enableHighAccuracy: true,
        timeout: this.browserLocationTimeoutMs,
        maximumAge: 60000,
      }
    );
  }

  laTinNhanCuaToi(tinNhan: TinNhan): boolean {
    return this.nguoiDungId !== null && tinNhan.nguoiGuiId === this.nguoiDungId;
  }

  googleMapsUrl(tinNhan: TinNhan): string {
    return `https://www.google.com/maps?q=${tinNhan.viDo},${tinNhan.kinhDo}`;
  }

  private startAutoRefresh(): void {
    this.stopAutoRefresh();
    if (typeof window === 'undefined') {
      return;
    }

    this.refreshTimerId = setInterval(() => this.taiTinNhan(true), this.refreshMs);
  }

  private stopAutoRefresh(): void {
    if (this.refreshTimerId !== null) {
      clearInterval(this.refreshTimerId);
      this.refreshTimerId = null;
    }
  }

  private guiViTriTheoToaDo(viDo: number, kinhDo: number, fallbackNoiDung: string): void {
    this.locationLookupService
      .layDiaChiGanDung(viDo, kinhDo)
      .pipe(
        timeout({ first: this.reverseGeocodeTimeoutMs }),
        catchError(() => of(fallbackNoiDung)),
        switchMap((diaChi) =>
          this.tinNhanService.guiTinNhanViTri(
            this.phongChatId as number,
            viDo,
            kinhDo,
            diaChi
          )
        )
      )
      .pipe(finalize(() => this.isSendingLocation.set(false)))
      .subscribe({
        next: (tinNhan) => {
          this.danhSachTinNhan.update((danhSach) => [...danhSach, tinNhan]);
          this.taiTinNhan(true);
        },
        error: (err) => {
          this.errorMessage.set(err?.message ?? 'Gửi vị trí thất bại');
          this.capNhatGiaoDien();
        },
      });
  }

  private laMoiTruongGuiViTriHopLe(): boolean {
    if (typeof window === 'undefined' || window.isSecureContext !== false) {
      return true;
    }

    const hostname = window.location?.hostname;
    return hostname === 'localhost' || hostname === '127.0.0.1' || hostname === '::1';
  }

  private xuLyLoiLayViTri(error: GeolocationPositionError): void {
    switch (error.code) {
      case 1:
        this.hienThiLoiGuiViTri('Không thể gửi vị trí. Hãy cho phép quyền vị trí trong trình duyệt.');
        break;
      case 2:
        this.hienThiLoiGuiViTri('Không thể gửi vị trí vì GPS hoặc tín hiệu vị trí không khả dụng.');
        break;
      case 3:
        this.hienThiLoiGuiViTri('Không thể gửi vị trí vì quá thời gian lấy vị trí.');
        break;
      default:
        this.hienThiLoiGuiViTri('Không lấy được vị trí hiện tại.');
        break;
    }
  }

  private hienThiLoiGuiViTri(message: string): void {
    this.isSendingLocation.set(false);
    this.errorMessage.set(message);
    this.capNhatGiaoDien();
  }

  private capNhatGiaoDien(): void {
    this.changeDetectorRef.detectChanges();
  }
}
