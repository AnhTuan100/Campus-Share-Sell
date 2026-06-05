import { CommonModule, isPlatformBrowser } from '@angular/common';
import { Component, Inject, OnInit, PLATFORM_ID } from '@angular/core';
import { FormsModule } from '@angular/forms';
import { Router, RouterModule } from '@angular/router';
import { AuthService } from '../services/auth-service';
import { SanPhamPayload, SanPhamService } from '../services/san-pham-service';
import { SanPhamList } from '../san-pham-list/san-pham-list';
import { DanhMucService } from '../services/danh-muc-service';
import { DanhMucSanPham } from '../models/san-pham-model';

@Component({
  selector: 'app-trang-chu',
  standalone: true,
  imports: [CommonModule, FormsModule, RouterModule, SanPhamList],
  templateUrl: './trang-chu.html',
  styleUrl: './trang-chu.css',
})
export class TrangChu implements OnInit {
  reloadListKey = 0;
  isCreating = false;
  isBrowser = false;

  postMessage = '';
  postError = '';

  createForm: SanPhamPayload = {
    tieuDe: '',
    moTa: '',
    gia: 0,
    loai: 'SALE',
    trangThai: 'AVAILABLE',
    hinhAnh: '',
    danhMuc: null,
  };
  danhMucId: number | null = null;
  danhSachDanhMuc: DanhMucSanPham[] = [];

  constructor(
    private authService: AuthService,
    private sanPhamService: SanPhamService,
    private danhMucService: DanhMucService,
    private router: Router,
    @Inject(PLATFORM_ID) private platformId: object
  ) {
    this.isBrowser = isPlatformBrowser(this.platformId);
  }

  ngOnInit(): void {
    if (this.isBrowser) {
      this.loadDanhMuc();
    }
  }

  loadDanhMuc(): void {
    this.danhMucService.getAll().subscribe({
      next: (danhSachDanhMuc) => {
        this.danhSachDanhMuc = danhSachDanhMuc;
      },
      error: (err) => {
        console.error('Lỗi tải danh mục', err);
      }
    });
  }

  isLoggedIn(): boolean {
    return this.authService.isLoggedIn();
  }

  getRole(): string {
    return this.authService.getRole();
  }

  getTenNguoiDung(): string {
    return this.authService.getTenNguoiDung();
  }

  logout(): void {
    this.authService.logout();
    this.postMessage = '';
    this.postError = '';
    this.reloadListKey++;
    this.router.navigate(['/login']);
  }

  dongBoTrangThaiTheoLoai(): void {
    if (this.createForm.trangThai === 'AVAILABLE') {
      return;
    }
    this.createForm.trangThai =
      this.createForm.loai === 'RENT' ? 'RENTED' : 'SOLD';
  }

  taoBaiDang(): void {
    if (!this.isLoggedIn()) {
      this.postError = 'Bạn cần đăng nhập để đăng bài';
      return;
    }

    this.isCreating = true;
    this.postMessage = '';
    this.postError = '';

    this.createForm.danhMuc = this.danhMucId ? { id: this.danhMucId } : null;

    console.log('taoBaiDang: Gửi payload', this.createForm);

    this.sanPhamService.create(this.createForm).subscribe({
      next: (res) => {
        console.log('taoBaiDang: Đăng bài thành công!', res);
        this.isCreating = false;
        this.postMessage = 'Đăng bài thành công!';
        this.createForm = {
          tieuDe: '',
          moTa: '',
          gia: 0,
          loai: 'SALE',
          trangThai: 'AVAILABLE',
          hinhAnh: '',
          danhMuc: null,
        };
        this.danhMucId = null;
        this.reloadListKey++;
      },
      error: (err: any) => {
        console.error('taoBaiDang: Đăng bài thất bại!', err);
        this.isCreating = false;
        this.postError = err?.message ?? 'Đăng bài thất bại. Vui lòng thử lại.';
      },
    });
  }
}
