import { ChangeDetectorRef, Component, Input, OnChanges, OnInit, SimpleChanges } from '@angular/core';
import { CommonModule } from '@angular/common';
import { RouterModule } from '@angular/router';
import { Observable } from 'rxjs';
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
  private currentKeyword = '';

  constructor(
    private spService: SanPhamService,
    private authService: AuthService,
    private cdr: ChangeDetectorRef
  ) { }

  ngOnInit(): void {
    this.loadSanPham();
  }

  ngOnChanges(changes: SimpleChanges): void {
    if (changes['reloadTrigger'] && !changes['reloadTrigger'].firstChange) {
      this.loadSanPham();
    }
  }

  loadSanPham(): void {
    this.isSearched = false;
    this.currentKeyword = '';
    this.loadFromRequest(this.getDefaultRequest());
  }

  searchSanPham(keyword: string): void {
    this.currentKeyword = keyword.trim();
    this.isSearched = true;
    this.loadFromRequest(this.spService.search(this.currentKeyword), true);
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
        this.reloadCurrentList('Đã xóa bài đăng thành công');
      },
      error: (err) => {
        this.actionError = err?.message ?? 'Xóa bài đăng thất bại';
      },
    });
  }

  private loadFromRequest(request: Observable<SanPham[]>, keepSearchState = false): void {
    this.isLoading = true;
    this.actionMessage = '';
    this.actionError = '';

    request.subscribe({
      next: (danhSachSanPham) => {
        this.danhSach = danhSachSanPham;
        this.isLoading = false;
        if (!keepSearchState) {
          this.isSearched = false;
        }
        this.cdr.detectChanges();
      },
      error: (err) => {
        this.actionError = err?.message ?? 'Không thể tải danh sách sản phẩm';
        this.isLoading = false;
        this.cdr.detectChanges();
      },
    });
  }

  private reloadCurrentList(successMessage: string): void {
    this.isLoading = true;
    this.actionError = '';
    this.actionMessage = '';

    this.getCurrentRequest().subscribe({
      next: (danhSachSanPham) => {
        this.danhSach = danhSachSanPham;
        this.isLoading = false;
        this.actionMessage = successMessage;
        this.cdr.detectChanges();
      },
      error: (err) => {
        this.isLoading = false;
        this.actionError = err?.message ?? 'Không thể tải lại danh sách sản phẩm';
        this.cdr.detectChanges();
      },
    });
  }

  private getCurrentRequest(): Observable<SanPham[]> {
    if (this.mode !== 'my-posts' && this.isSearched) {
      return this.spService.search(this.currentKeyword);
    }

    return this.getDefaultRequest();
  }

  private getDefaultRequest(): Observable<SanPham[]> {
    return this.mode === 'my-posts'
      ? this.spService.getMyPosts()
      : this.spService.getAllSanPham();
  }
}
