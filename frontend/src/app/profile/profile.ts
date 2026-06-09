import { ChangeDetectorRef, Component, Inject, OnInit, PLATFORM_ID } from '@angular/core';
import { CommonModule, Location, isPlatformBrowser } from '@angular/common';
import { finalize, forkJoin, timeout } from 'rxjs';
import { Router } from '@angular/router';
import { FormsModule } from '@angular/forms';
import { AuthService } from '../services/auth-service';
import { HttpService } from '../services/http-service';
import { NguoiDungSanPham } from '../models/san-pham-model';
import { SanPhamList } from '../san-pham-list/san-pham-list';
import { GiaoDich } from '../models/giao-dich-model';
import { GiaoDichService } from '../services/giao-dich-service';

@Component({
  selector: 'app-profile',
  standalone: true,
  imports: [CommonModule, FormsModule, SanPhamList],
  templateUrl: './profile.html',
  styleUrl: './profile.css',
})
export class Profile implements OnInit {
  private readonly profileTimeoutMs = 8000;

  user: NguoiDungSanPham | null = null;
  profileLoading = true;
  error = '';
  successMessage = '';
  isEditing = false;
  isSubmitting = false;
  activeTab = 'personal';
  isBrowser = false;

  editForm: any = {
    tenNguoiDung: '',
    sdt: '',
    email: ''
  };

  giaoDichMua: GiaoDich[] = [];
  giaoDichBan: GiaoDich[] = [];
  myPostsReloadKey = 0;
  gdMessage = '';
  gdError = '';
  gdLoading = false;

  constructor(
    private httpService: HttpService,
    private authService: AuthService,
    private giaoDichService: GiaoDichService,
    private router: Router,
    private location: Location,
    private cdr: ChangeDetectorRef,
    @Inject(PLATFORM_ID) private platformId: object
  ) {
    this.isBrowser = isPlatformBrowser(this.platformId);
  }

  ngOnInit(): void {
    if (this.isBrowser) {
      if (!this.authService.isLoggedIn()) {
        this.router.navigate(['/login']);
        return;
      }
      this.loadProfile();
      this.loadGiaoDich();
    }
  }

  setActiveTab(tab: string): void {
    this.activeTab = tab;
    this.successMessage = '';
    this.error = '';
    this.gdMessage = '';
    this.gdError = '';
  }

  loadProfile(): void {
    this.profileLoading = true;
    this.error = '';

    this.httpService.get<NguoiDungSanPham>('user/profile')
      .pipe(
        timeout({ first: this.profileTimeoutMs }),
        finalize(() => {
          this.profileLoading = false;
          this.cdr.detectChanges();
        })
      )
      .subscribe({
        next: (profileData) => {
          this.user = profileData;
          this.profileLoading = false;
          this.cdr.detectChanges();
        },
        error: (err) => {
          this.user = null;
          this.error = err?.message ?? 'Khong tai duoc thong tin ca nhan. Vui long thu lai.';
        }
      });
  }

  getGiaoDichTrangThaiLabel(trangThai?: string): string {
    if (trangThai === 'DANG_THUE') return 'Đang thuê';
    if (trangThai === 'HOAN_THANH') return 'Hoàn thành';
    return trangThai || 'Không rõ';
  }

  goBack(): void {
    this.location.back();
  }

  startEdit(): void {
    if (this.user) {
      this.editForm = {
        tenNguoiDung: this.user.tenNguoiDung,
        sdt: this.user.sdt,
        email: this.user.email
      };
      this.isEditing = true;
      this.successMessage = '';
      this.error = '';
    }
  }

  cancelEdit(): void {
    this.isEditing = false;
  }

  loadGiaoDich(): void {
    this.gdLoading = true;
    this.gdError = '';
    forkJoin({
      cuaToi: this.giaoDichService.getCuaToi(),
      banRa: this.giaoDichService.getBanRa()
    }).subscribe({
      next: (result) => {
        this.giaoDichMua = result.cuaToi;
        this.giaoDichBan = result.banRa;
        this.gdLoading = false;
        this.cdr.detectChanges();
      },
      error: (err) => {
        this.gdError = 'Không tải được lịch sử giao dịch';
        this.gdLoading = false;
        this.cdr.detectChanges();
      }
    });
  }

  ketThucThue(gd: GiaoDich): void {
    if (!confirm('Xác nhận kết thúc thuê và trả đồ?')) return;
    this.gdMessage = '';
    this.gdError = '';
    this.giaoDichService.ketThuc(gd.id).subscribe({
      next: () => {
        this.gdMessage = 'Đã kết thúc thuê. Sản phẩm trở lại trạng thái sẵn sàng.';
        this.myPostsReloadKey++;
        this.loadGiaoDich();
      },
      error: (err) => {
        this.gdError = err?.message ?? 'Không thể kết thúc giao dịch';
      },
    });
  }

  coTheKetThucBenMua(gd: GiaoDich): boolean {
    return false;
  }

  coTheKetThucBenBan(gd: GiaoDich): boolean {
    const trangThai = gd.trangThai ?? 'DANG_THUE';
    return trangThai === 'DANG_THUE' && gd.sanPham?.loai === 'RENT';
  }

  saveProfile(): void {
    this.isSubmitting = true;
    this.error = '';
    this.successMessage = '';
    
    this.httpService.put<NguoiDungSanPham>('user/profile', this.editForm).subscribe({
      next: (updatedProfile) => {
        this.user = updatedProfile;
        this.isEditing = false;
        this.isSubmitting = false;
        this.successMessage = 'Cập nhật thông tin thành công!';
        
        if (typeof window !== 'undefined') {
          localStorage.setItem('tenNguoiDung', updatedProfile.tenNguoiDung);
        }
      },
      error: (err) => {
        this.isSubmitting = false;
        this.error = err?.message || 'Lỗi khi cập nhật thông tin';
      }
    });
  }
}
