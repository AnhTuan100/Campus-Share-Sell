import { CommonModule } from '@angular/common';
import { ChangeDetectorRef, Component, ElementRef, OnDestroy, OnInit, signal, ViewChild } from '@angular/core';
import { FormsModule } from '@angular/forms';
import { ActivatedRoute, RouterLink } from '@angular/router';
import { catchError, EMPTY, finalize, of, Subscription, switchMap, timeout } from 'rxjs';
import { TinNhan, TinNhanCursor } from '../models/chat-model';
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
  readonly maxMessageLength = 5000;
  private readonly refreshMs = 5000;
  private readonly reverseGeocodeTimeoutMs = 2500;
  private readonly browserLocationTimeoutMs = 10000;
  private refreshTimerId: ReturnType<typeof setInterval> | null = null;
  private routeSubscription?: Subscription;
  private messageRequest?: Subscription;
  private fetchingMessages = false;
  private pendingMessageId = -1;
  private roomEpoch = 0;
  private readSerial = 0;
  private forwardCursor = 0;
  private destroyed = false;
  private lastReadError: string | null = null;
  private textRequest?: Subscription;
  private locationRequest?: Subscription;
  readonly maxRenderedMessages = 500;
  readonly hasOlder = signal(false);
  readonly historyMode = signal(false);
  readonly isLoadingOlder = signal(false);
  readonly ready = signal(false);
  @ViewChild('messageList') private messageList?: ElementRef<HTMLElement>;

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
    this.destroyed = false;
    this.nguoiDungId = this.authService.getUserId();
    this.routeSubscription?.unsubscribe();
    this.routeSubscription = this.route.paramMap.subscribe((params) => {
      const id = Number(params.get('phongChatId'));
      this.cancelRoomWork();
      if (this.phongChatId !== id) this.noiDungMoi.set('');
      this.danhSachTinNhan.set([]);
      this.ready.set(false); this.forwardCursor = 0; this.historyMode.set(false); this.hasOlder.set(false);
      if (!Number.isSafeInteger(id) || id <= 0) {
        this.messageRequest?.unsubscribe();
        this.phongChatId = null;
        this.danhSachTinNhan.set([]);
        this.isLoading.set(false);
        this.errorMessage.set('Phòng chat không hợp lệ');
        this.stopAutoRefresh();
        return;
      }

      if (this.phongChatId !== id) {
        this.danhSachTinNhan.set([]);
      }
      this.phongChatId = id;
      this.taiTinNhan();
      this.startAutoRefresh();
    });
  }

  ngOnDestroy(): void {
    this.destroyed = true;
    this.cancelRoomWork();
    this.stopAutoRefresh();
    this.routeSubscription?.unsubscribe();
    this.messageRequest?.unsubscribe();
  }

  taiTinNhan(silent = false, force = false): void {
    if (!this.phongChatId || this.destroyed || (silent && this.historyMode())) return;
    if (silent && !force && (this.isSendingText() || this.fetchingMessages)) return;
    if (!silent) {
      this.historyMode.set(false); this.forwardCursor = 0; this.ready.set(false);
      this.hasOlder.set(false); this.danhSachTinNhan.set([]); this.isLoading.set(true); this.errorMessage.set('');
    }
    this.readPage(silent && this.ready() ? { size: 50, afterId: this.forwardCursor } : { size: 50 }, 3, !silent);
  }

  private readPage(cursor: TinNhanCursor, budget: number, initial = false): void {
    const room = this.phongChatId;
    if (!room || this.destroyed) return;
    const epoch = this.roomEpoch, serial = ++this.readSerial;
    this.messageRequest?.unsubscribe(); this.fetchingMessages = true;
    this.messageRequest = this.tinNhanService
      .layTrang(room, cursor)
      .pipe(finalize(() => { if (epoch === this.roomEpoch && serial === this.readSerial) {
        this.fetchingMessages = false; this.isLoadingOlder.set(false);
      } }))
      .subscribe({
        next: page => {
          if (epoch !== this.roomEpoch || serial !== this.readSerial) return;
          if (page.items.some(item => item.phongChatId !== room || !Number.isSafeInteger(item.id) || item.id <= 0)) {
            this.isLoading.set(false); this.lastReadError = 'Dữ liệu tin nhắn không hợp lệ';
            this.errorMessage.set(this.lastReadError); return;
          }
          if (this.errorMessage() === this.lastReadError) this.errorMessage.set('');
          this.lastReadError = null;
          const list = this.messageList?.nativeElement;
          const anchor = list?.querySelector<HTMLElement>('.message-row');
          const top = anchor?.getBoundingClientRect().top;
          if (cursor.afterId === undefined) this.hasOlder.set(page.hasMore);
          this.mergeMessages(page.items, undefined, initial);
          if (cursor.beforeId === undefined) {
            this.forwardCursor = Math.max(this.forwardCursor, ...page.items.map(item => item.id));
            this.ready.set(true);
          }
          this.isLoading.set(false); this.isLoadingOlder.set(false);
          this.capNhatGiaoDien();
          if (cursor.beforeId !== undefined && list && anchor?.isConnected && top !== undefined) {
            list.scrollTop += anchor.getBoundingClientRect().top - top;
          }
          if (cursor.afterId !== undefined && page.hasMore && budget > 1 && this.forwardCursor > cursor.afterId) {
            queueMicrotask(() => {
              if (!this.destroyed && epoch === this.roomEpoch && serial === this.readSerial && !this.historyMode()) {
                this.readPage({ size: 50, afterId: this.forwardCursor }, budget - 1);
              }
            });
          }
        },
        error: err => {
          if (epoch !== this.roomEpoch || serial !== this.readSerial) return;
          this.isLoading.set(false); this.isLoadingOlder.set(false);
          if (err?.status === 401 || err?.status === 403) {
            this.cancelRoomWork();
            this.danhSachTinNhan.set([]); this.ready.set(false); this.hasOlder.set(false); this.stopAutoRefresh();
          }
          this.lastReadError = err?.message ?? 'Không tải được tin nhắn';
          this.errorMessage.set(this.lastReadError!);
          this.capNhatGiaoDien();
        },
      });
  }

  taiTinCu(): void {
    if (!this.hasOlder() || this.fetchingMessages || this.isSendingText() || this.isSendingLocation()) return;
    const oldest = this.danhSachTinNhan().find(item => item.id > 0)?.id;
    if (!oldest) return;
    this.historyMode.set(true); this.isLoadingOlder.set(true); this.errorMessage.set('');
    this.readPage({ size: 50, beforeId: oldest }, 1);
  }

  veTinMoiNhat(): void {
    if (this.isSendingText() || this.isSendingLocation()) return;
    this.taiTinNhan(); this.startAutoRefresh();
  }

  private mergeMessages(incoming: TinNhan[], removeId?: number, forceBottom = false): void {
    const list = this.messageList?.nativeElement;
    const nearBottom = !list || list.scrollHeight - list.clientHeight - list.scrollTop < 80;
    const rows = new Map<number, TinNhan>();
    for (const item of [...this.danhSachTinNhan(), ...incoming]) {
      if (item.id !== removeId && item.phongChatId === this.phongChatId && Number.isSafeInteger(item.id) && item.id !== 0) rows.set(item.id, item);
    }
    const pending = [...rows.values()].filter(item => item.id < 0).slice(-this.maxRenderedMessages);
    const confirmed = [...rows.values()].filter(item => item.id > 0).sort((a, b) => a.id - b.id);
    const limit = this.maxRenderedMessages - pending.length;
    if (!this.historyMode() && confirmed.length > limit) this.hasOlder.set(true);
    this.danhSachTinNhan.set([...(limit === 0 ? [] : this.historyMode() ? confirmed.slice(0, limit) : confirmed.slice(-limit)), ...pending]);
    this.capNhatGiaoDien();
    if (!this.historyMode() && (forceBottom || nearBottom)) {
      const current = this.messageList?.nativeElement;
      if (current) current.scrollTop = current.scrollHeight;
    }
  }

  private cancelRoomWork(): void {
    this.roomEpoch++; this.readSerial++;
    this.lastReadError = null;
    this.messageRequest?.unsubscribe(); this.textRequest?.unsubscribe(); this.locationRequest?.unsubscribe();
    this.fetchingMessages = false; this.isLoadingOlder.set(false); this.isSendingText.set(false); this.isSendingLocation.set(false);
  }

  guiTinNhan(): void {
    const noiDung = this.noiDungMoi().trim();
    if (!noiDung || !this.phongChatId || !this.nguoiDungId || this.isSendingText() || this.historyMode() || !this.ready()) {
      return;
    }

    if (noiDung.length > this.maxMessageLength) {
      this.errorMessage.set('Tin nhắn không được vượt quá 5.000 ký tự.');
      return;
    }

    this.isSendingText.set(true);
    const room = this.phongChatId, epoch = this.roomEpoch;
    this.errorMessage.set('');
    const optimisticMessage: TinNhan = {
      id: this.pendingMessageId--,
      phongChatId: this.phongChatId,
      nguoiGuiId: this.nguoiDungId,
      loaiTinNhan: 'TEXT',
      noiDung,
    };
    this.mergeMessages([optimisticMessage]);
    this.noiDungMoi.set('');
    this.capNhatGiaoDien();

    this.textRequest = this.tinNhanService
      .guiTinNhanText(room, noiDung)
      .pipe(
        finalize(() => {
          if (epoch !== this.roomEpoch) return;
          this.isSendingText.set(false);
          this.capNhatGiaoDien();
        })
      )
      .subscribe({
        next: message => {
          if (epoch !== this.roomEpoch) return;
          this.mergeMessages(message.phongChatId === room ? [message] : [], optimisticMessage.id);
          this.taiTinNhan(true, true);
        },
        error: (err) => {
          if (epoch !== this.roomEpoch) return;
          this.danhSachTinNhan.update((tinNhan) =>
            tinNhan.filter((item) => item.id !== optimisticMessage.id)
          );
          if (!this.noiDungMoi()) this.noiDungMoi.set(noiDung);
          this.errorMessage.set(err?.message ?? 'Gửi tin nhắn thất bại');
          this.capNhatGiaoDien();
        },
      });
  }

  guiViTri(): void {
    if (!this.phongChatId || !this.nguoiDungId || this.isSendingLocation() || this.historyMode() || !this.ready()) {
      return;
    }

    this.isSendingLocation.set(true);
    const room = this.phongChatId, epoch = this.roomEpoch;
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
        if (epoch !== this.roomEpoch || this.destroyed) return;
        const viDo = position.coords.latitude;
        const kinhDo = position.coords.longitude;

        this.guiViTriTheoToaDo(viDo, kinhDo, 'Vị trí của tôi', room, epoch);
      },
      (error) => {
        if (epoch !== this.roomEpoch || this.destroyed) return;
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

  trackTinNhan(_index: number, tinNhan: TinNhan): number {
    return tinNhan.id;
  }

  private startAutoRefresh(): void {
    this.stopAutoRefresh();
    if (typeof window === 'undefined') {
      return;
    }

    this.refreshTimerId = setInterval(() => {
      if (typeof document === 'undefined' || document.visibilityState !== 'hidden') {
        this.taiTinNhan(true);
      }
    }, this.refreshMs);
  }

  private stopAutoRefresh(): void {
    if (this.refreshTimerId !== null) {
      clearInterval(this.refreshTimerId);
      this.refreshTimerId = null;
    }
  }

  private guiViTriTheoToaDo(viDo: number, kinhDo: number, fallbackNoiDung: string, room: number, epoch: number): void {
    this.locationRequest = this.locationLookupService
      .layDiaChiGanDung(viDo, kinhDo)
      .pipe(
        timeout({ first: this.reverseGeocodeTimeoutMs }),
        catchError(() => of(fallbackNoiDung)),
        switchMap((diaChi) =>
          epoch !== this.roomEpoch || this.destroyed ? EMPTY : this.tinNhanService.guiTinNhanViTri(
            room,
            viDo,
            kinhDo,
            diaChi
          )
        )
      )
      .pipe(finalize(() => { if (epoch === this.roomEpoch) this.isSendingLocation.set(false); }))
      .subscribe({
        next: (tinNhan) => {
          if (epoch !== this.roomEpoch) return;
          this.mergeMessages(tinNhan.phongChatId === room ? [tinNhan] : []);
          this.taiTinNhan(true, true);
        },
        error: (err) => {
          if (epoch !== this.roomEpoch) return;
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
    if (!this.destroyed) this.changeDetectorRef.detectChanges();
  }
}
