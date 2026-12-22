import { ProductImageDirective } from '../product-image.directive';
import { ChangeDetectorRef, Component, OnDestroy, OnInit } from '@angular/core';
import { CommonModule, Location } from '@angular/common';
import { FormsModule } from '@angular/forms';
import { ActivatedRoute, Router, RouterLink } from '@angular/router';
import { SanPham } from '../models/san-pham-model';
import { AuthService } from '../services/auth-service';
import { SanPhamPayload, SanPhamService } from '../services/san-pham-service';
import { GiaoDichService } from '../services/giao-dich-service';
import { DanhMucService } from '../services/danh-muc-service';
import { DanhMucSanPham } from '../models/san-pham-model';
import { PhongChatService } from '../services/phong-chat-service';
import { PhongChatNguoiMua } from '../models/chat-model';
import { productImageSelectionError } from '../models/product-image-upload';

@Component({
  selector: 'app-san-pham-detail',
  imports: [ProductImageDirective, CommonModule, FormsModule, RouterLink],
  templateUrl: './san-pham-detail.html',
  styleUrl: './san-pham-detail.css',
})
export class SanPhamDetail implements OnInit, OnDestroy {
  private readonly phongChatRefreshMs = 5000;
  private phongChatRefreshTimerId: ReturnType<typeof setInterval> | null = null;

  sanPham?: SanPham;
  isEditMode = false;
  isSubmitting = false;
  actionMessage = '';
  actionError = '';
  isOrdering = false;
  isStartingChat = false;
  isLoading = false;
  loadFailed = false;
  isLoadingPhongChat = false;
  phongChatError = '';
  private autoEdit = false;
  danhSachDanhMuc: DanhMucSanPham[] = [];
  danhSachPhongChatNguoiMua: PhongChatNguoiMua[] = [];
  danhMucId: number | null = null;
  anhMoi: File | null = null;
  imageSelectionError = '';

  editPayload: SanPhamPayload = {
    tieuDe: '',
    moTa: '',
    gia: 0,
    loai: 'SALE',
    trangThai: 'AVAILABLE',
    hinhAnh: '',
    danhMuc: null,
  };

  constructor(
    private route: ActivatedRoute,
    private spService: SanPhamService,
    private authService: AuthService,
    private giaoDichService: GiaoDichService,
    private danhMucService: DanhMucService,
    private phongChatService: PhongChatService,
    private router: Router,
    private cdr: ChangeDetectorRef,
    private location: Location
  ) { }

  ngOnInit(): void {
    this.loadDanhMuc();
    this.route.queryParamMap.subscribe((query) => {
      this.autoEdit = query.get('edit') === '1';
      if (this.autoEdit && this.sanPham && this.canManagePost()) {
        this.batDauChinhSua();
      } else if (!this.autoEdit) {
        this.isEditMode = false;
      }
    });

    this.route.params.subscribe((params) => {
      const id = Number(params['id']);
      this.sanPham = undefined;
      this.isEditMode = false;
      this.isLoading = false;
      this.loadFailed = false;
      this.actionError = '';
      this.actionMessage = '';
      this.stopPhongChatAutoRefresh();

      this.autoEdit = this.route.snapshot.queryParamMap.get('edit') === '1';

      if (!id || Number.isNaN(id)) {
        this.loadFailed = true;
        this.actionError = 'ID sản phẩm không hợp lệ';
        return;
      }
      this.loadById(id);
    });
  }

  loadDanhMuc(): void {
    this.danhMucService.getAll().subscribe({
      next: (danhSachDanhMuc) => {
        this.danhSachDanhMuc = danhSachDanhMuc;
      },
      error: () => {
      }
    });
  }

  loadById(id: number): void {
    this.isLoading = true;
    this.loadFailed = false;
    this.spService.getById(id).subscribe({
      next: (sanPhamDetail) => {
        this.sanPham = sanPhamDetail;
        this.isLoading = false;
        if (this.autoEdit && this.canManagePost()) {
          this.batDauChinhSua();
        }
        if (this.canManagePost()) {
          this.loadPhongChatNguoiMua(sanPhamDetail.id);
          this.startPhongChatAutoRefresh(sanPhamDetail.id);
        } else {
          this.danhSachPhongChatNguoiMua = [];
          this.stopPhongChatAutoRefresh();
        }
        this.cdr.detectChanges();
      },
      error: (err) => {
        this.isLoading = false;
        this.loadFailed = true;
        this.actionError = err?.message ?? 'Không tải được chi tiết sản phẩm';
      },
    });
  }

  ngOnDestroy(): void {
    this.stopPhongChatAutoRefresh();
  }

  dongBoTrangThaiTheoLoai(): void {
    if (this.editPayload.trangThai === 'AVAILABLE') {
      return;
    }
    this.editPayload.trangThai =
      this.editPayload.loai === 'RENT' ? 'RENTED' : 'SOLD';
  }

  canManagePost(): boolean {
    if (!this.sanPham || !this.authService.isLoggedIn()) {
      return false;
    }
    if (this.authService.isAdmin()) {
      return true;
    }
    const userId = this.authService.getUserId();
    return userId !== null && this.sanPham.nguoiDung?.id === userId;
  }

  batDauChinhSua(): void {
    if (!this.sanPham || !this.canManagePost()) {
      return;
    }
    this.danhMucId = this.sanPham.danhMuc ? this.sanPham.danhMuc.id : null;
    this.editPayload = {
      tieuDe: this.sanPham.tieuDe,
      moTa: this.sanPham.moTa,
      gia: this.sanPham.gia,
      loai: this.sanPham.loai,
      trangThai: this.sanPham.trangThai,
      hinhAnh: this.sanPham.hinhAnh,
      danhMuc: this.sanPham.danhMuc,
    };
    this.boAnhMoi();
    this.isEditMode = true;
    this.dongBoTrangThaiTheoLoai();
    this.actionError = '';
    this.actionMessage = '';
  }

  huyChinhSua(): void {
    this.isEditMode = false;
    this.boAnhMoi();
    this.xoaQueryParamEdit();
  }

  chonAnhMoi(event: Event): void {
    const input = event.target as HTMLInputElement;
    const file = input.files?.[0] ?? null;
    this.imageSelectionError = productImageSelectionError(file);
    this.actionError = this.imageSelectionError;
    this.anhMoi = this.imageSelectionError ? null : file;
    if (this.imageSelectionError) input.value = '';
  }

  boAnhMoi(): void {
    this.anhMoi = null;
    this.imageSelectionError = '';
    this.actionError = '';
  }

  luuChinhSua(): void {
    if (!this.sanPham || !this.canManagePost() || this.isSubmitting) {
      return;
    }
    const imageError = this.imageSelectionError || productImageSelectionError(this.anhMoi);
    if (imageError) { this.actionError = imageError; return; }

    this.isSubmitting = true;
    this.actionError = '';
    this.actionMessage = '';

    this.editPayload.danhMuc = this.danhMucId ? { id: this.danhMucId } : null;

    const request = this.anhMoi
      ? this.spService.updateWithImage(this.sanPham.id, this.editPayload, this.anhMoi)
      : this.spService.update(this.sanPham.id, this.editPayload);

    request.subscribe({
      next: (updatedSanPham) => {
        this.sanPham = updatedSanPham;
        this.isEditMode = false;
        this.isSubmitting = false;
        this.anhMoi = null;
        this.actionMessage = 'Đã cập nhật bài đăng thành công';
        this.cdr.markForCheck();
        this.xoaQueryParamEdit();
      },
      error: (err) => {
        this.isSubmitting = false;
        this.actionError = err?.message ?? 'Cập nhật bài đăng thất bại';
        this.cdr.markForCheck();
      },
    });
  }

  xoaSanPham(): void {
    if (!this.sanPham || !this.canManagePost() || this.isSubmitting) {
      return;
    }

    if (typeof window !== 'undefined') {
      const accepted = window.confirm(`Bạn có chắc chắn muốn xóa "${this.sanPham.tieuDe}"?`);
      if (!accepted) {
        return;
      }
    }

    this.isSubmitting = true;
    this.actionError = '';
    this.actionMessage = '';

    this.spService.delete(this.sanPham.id).subscribe({
      next: () => {
        this.isSubmitting = false;
        this.router.navigateByUrl('/');
      },
      error: (err) => {
        this.isSubmitting = false;
        this.actionError = err?.message ?? 'Xóa bài đăng thất bại';
      },
    });
  }

  goBack(): void {
    this.location.back();
  }

  datHang(): void {
    if (!this.sanPham) return;
    
    if (!this.authService.isLoggedIn()) {
      this.router.navigate(['/login']);
      return;
    }
    
    if (typeof window !== 'undefined') {
      const type = this.sanPham.loai === 'RENT' ? 'thuê' : 'mua';
      const accepted = window.confirm(`Bạn muốn xác nhận ${type} sản phẩm này?`);
      if (!accepted) return;
    }

    const sanPhamId = this.sanPham.id;
    this.isOrdering = true;
    this.actionError = '';
    this.actionMessage = '';

    this.giaoDichService.datHang(sanPhamId).subscribe({
      next: () => {
        this.isOrdering = false;
        this.actionMessage = 'Đặt hàng thành công! Trạng thái đã được cập nhật.';
        this.loadById(sanPhamId);
      },
      error: (err) => {
        this.isOrdering = false;
        this.actionError = err?.message || 'Có lỗi xảy ra khi đặt hàng';
      }
    });
  }

  chatVoiNguoiBan(): void {
    if (!this.sanPham || this.isStartingChat) {
      return;
    }

    if (!this.authService.isLoggedIn()) {
      this.router.navigate(['/login']);
      return;
    }

    const nguoiMuaId = this.authService.getUserId();
    if (!nguoiMuaId) {
      this.router.navigate(['/login']);
      return;
    }

    this.isStartingChat = true;
    this.actionError = '';
    this.actionMessage = '';

    this.phongChatService
      .taoHoacLayPhongChat({
        sanPhamId: this.sanPham.id,
      })
      .subscribe({
        next: (phongChat) => {
          this.isStartingChat = false;
          this.router.navigate(['/chat', phongChat.id]);
        },
        error: (err) => {
          this.isStartingChat = false;
          this.actionError = err?.message ?? 'Không mở được phòng chat';
        },
      });
  }

  loadPhongChatNguoiMua(sanPhamId: number, silent = false): void {
    if (!silent) {
      this.isLoadingPhongChat = true;
      this.phongChatError = '';
    }

    this.phongChatService.layTheoSanPham(sanPhamId).subscribe({
      next: (danhSachPhongChat) => {
        this.danhSachPhongChatNguoiMua = danhSachPhongChat;
        this.isLoadingPhongChat = false;
        this.cdr.detectChanges();
      },
      error: (err) => {
        this.danhSachPhongChatNguoiMua = [];
        this.isLoadingPhongChat = false;
        if (!silent) {
          this.phongChatError = err?.message ?? 'Không tải được danh sách người mua';
        }
        this.cdr.detectChanges();
      },
    });
  }

  moPhongChat(phongChatId: number): void {
    this.router.navigate(['/chat', phongChatId]);
  }

  private xoaQueryParamEdit(): void {
    this.router.navigate([], {
      relativeTo: this.route,
      queryParams: { edit: null },
      queryParamsHandling: 'merge'
    });
  }

  private startPhongChatAutoRefresh(sanPhamId: number): void {
    this.stopPhongChatAutoRefresh();
    if (typeof window === 'undefined') {
      return;
    }

    this.phongChatRefreshTimerId = setInterval(() => {
      if (this.canManagePost()) {
        this.loadPhongChatNguoiMua(sanPhamId, true);
      }
    }, this.phongChatRefreshMs);
  }

  private stopPhongChatAutoRefresh(): void {
    if (this.phongChatRefreshTimerId !== null) {
      clearInterval(this.phongChatRefreshTimerId);
      this.phongChatRefreshTimerId = null;
    }
  }
}
