import { ChangeDetectorRef, Component, Input, OnChanges, OnInit, SimpleChanges } from '@angular/core';
import { CommonModule } from '@angular/common';
import { RouterModule } from '@angular/router';
import { SanPham } from '../models/san-pham-model';
import { AuthService } from '../services/auth-service';
import { SanPhamService } from '../services/san-pham-service';

@Component({
  selector: 'app-san-pham-list',
  imports: [CommonModule, RouterModule],
  templateUrl: './san-pham-list.html',
  styleUrl: './san-pham-list.css',
})
export class SanPhamList implements OnInit, OnChanges {
  @Input() reloadTrigger = 0;
  @Input() mode: 'all' | 'my-posts' = 'all';

  danhSach: SanPham[] = [];
  isLoading = false;
  isSearched = false;
  actionMessage = '';
  actionError = '';

  constructor(
    private spService: SanPhamService,
    private authService: AuthService,
    private cdr: ChangeDetectorRef
  ) { }

  ngOnInit(): void {
    console.log('SanPhamList: ngOnInit');
    this.loadSanPham();
  }

  ngOnChanges(changes: SimpleChanges): void {
    console.log('SanPhamList: ngOnChanges', changes);
    if (changes['reloadTrigger'] && !changes['reloadTrigger'].firstChange) {
      console.log('SanPhamList: reloadTrigger thay đổi, tiến hành reload');
      this.loadSanPham();
    }
  }

  loadSanPham(): void {
    console.log('SanPhamList: Bắt đầu tải sản phẩm...');
    this.isLoading = true;
    this.actionMessage = '';
    this.actionError = '';

    const request = this.mode === 'my-posts' 
      ? this.spService.getMyPosts() 
      : this.spService.getAllSanPham();

    request.subscribe({
      next: (danhSachSanPham) => {
        console.log('SanPhamList: Tải sản phẩm thành công', danhSachSanPham);
        this.danhSach = danhSachSanPham;
        this.isLoading = false;
        this.cdr.detectChanges();
      },
      error: (err) => {
        console.error('SanPhamList: Lỗi tải sản phẩm', err);
        this.actionError = err?.message ?? 'Không thể tải danh sách sản phẩm';
        this.isLoading = false;
      },
    });
  }

  searchSanPham(keyword: string): void {
    this.isLoading = true;
    this.actionMessage = '';
    this.actionError = '';

    this.spService.search(keyword).subscribe({
      next: (danhSachSanPham) => {
        this.danhSach = danhSachSanPham;
        this.isLoading = false;
        this.isSearched = true;
        this.cdr.detectChanges();
      },
      error: (err) => {
        this.actionError = err?.message ?? 'Lỗi tìm kiếm';
        this.isLoading = false;
        this.isSearched = true;
      },
    });
  }

  canManagePost(sp: SanPham): boolean {
    if (!this.authService.isLoggedIn()) {
      return false;
    }
    if (this.authService.isAdmin()) {
      return true;
    }
    const userId = this.authService.getUserId();
    return userId !== null && sp.nguoiDung?.id === userId;
  }

  xoaSanPham(sp: SanPham): void {
    if (!this.canManagePost(sp)) {
      this.actionError = 'Bạn không có quyền xóa bài đăng này';
      return;
    }

    if (typeof window !== 'undefined') {
      const accepted = window.confirm(`Bạn có chắc chắn muốn xóa "${sp.tieuDe}"?`);
      if (!accepted) {
        return;
      }
    }

    this.spService.delete(sp.id).subscribe({
      next: () => {
        this.danhSach = this.danhSach.filter((spInList) => spInList.id !== sp.id);
        this.actionMessage = 'Đã xóa bài đăng thành công';
        this.actionError = '';
      },
      error: (err) => {
        this.actionError = err?.message ?? 'Xóa bài đăng thất bại';
      },
    });
  }
}
