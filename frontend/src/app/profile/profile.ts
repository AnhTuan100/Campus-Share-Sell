import { Component, OnInit } from '@angular/core';
import { CommonModule, Location } from '@angular/common';
import { forkJoin } from 'rxjs';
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
  user: NguoiDungSanPham | null = null;
  profileLoading = true;
  error = '';
  successMessage = '';
  isEditing = false;
  isSubmitting = false;

  editForm: any = {
    tenNguoiDung: '',
    sdt: '',
    email: ''
  };

  giaoDichMua: GiaoDich[] = [];
  giaoDichBan: GiaoDich[] = [];
  gdMessage = '';
  gdError = '';
  gdLoading = false;

  constructor(
    private httpService: HttpService,
    private authService: AuthService,
    private giaoDichService: GiaoDichService,
    private router: Router,
    private location: Location
  ) { }

  ngOnInit(): void {
    if (!this.authService.isLoggedIn()) {
      this.router.navigate(['/login']);
      return;
    }
    this.loadProfile();
    this.loadGiaoDich();
  }

  loadProfile(): void {
    this.profileLoading = true;
    this.httpService.get<NguoiDungSanPham>('user/profile').subscribe({
      next: (profileData) => {
        this.user = profileData;
        this.profileLoading = false;
      },
      error: (err) => {
        this.profileLoading = false;
        this.error = err?.message ?? 'Không tải được thông tin cá nhân';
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
      },
      error: (err) => {
        this.gdError = 'Không tải được lịch sử giao dịch';
        this.gdLoading = false;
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
        this.loadGiaoDich();
      },
      error: (err) => {
        this.gdError = err?.message ?? 'Không thể kết thúc giao dịch';
      },
    });
  }

  coTheKetThuc(gd: GiaoDich): boolean {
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
