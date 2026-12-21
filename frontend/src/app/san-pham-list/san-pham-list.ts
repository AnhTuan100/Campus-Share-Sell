import { ProductImageDirective } from '../product-image.directive';
import { ChangeDetectorRef, Component, Input, OnChanges, OnDestroy, OnInit, SimpleChanges } from '@angular/core';
import { CommonModule } from '@angular/common';
import { RouterModule } from '@angular/router';
import { Subscription } from 'rxjs';
import { SanPhamListItem } from '../models/san-pham-model';
import { AuthService } from '../services/auth-service';
import { SanPhamService } from '../services/san-pham-service';

@Component({
  selector: 'app-san-pham-list',
  imports: [ProductImageDirective, CommonModule, RouterModule],
  templateUrl: './san-pham-list.html',
  styleUrl: './san-pham-list.css',
})
export class SanPhamList implements OnInit, OnChanges, OnDestroy {
  @Input() reloadTrigger = 0;
  @Input() mode: 'all' | 'my-posts' = 'all';

  danhSach: SanPhamListItem[] = [];
  readonly pageSize = 12;
  page = 0;
  totalItems = 0;
  totalPages = 0;
  isLoading = false;
  isDeleting = false;
  isSearched = false;
  actionMessage = '';
  actionError = '';
  private currentKeyword = '';
  private loadSubscription?: Subscription;
  private deleteSubscription?: Subscription;

  constructor(
    private spService: SanPhamService,
    private authService: AuthService,
    private cdr: ChangeDetectorRef
  ) { }

  ngOnInit(): void {
    this.loadSanPham();
  }

  ngOnChanges(changes: SimpleChanges): void {
    if ((changes['reloadTrigger'] && !changes['reloadTrigger'].firstChange)
      || (changes['mode'] && !changes['mode'].firstChange)) {
      this.loadSanPham();
    }
  }

  ngOnDestroy(): void {
    this.loadSubscription?.unsubscribe();
    this.deleteSubscription?.unsubscribe();
  }

  loadSanPham(): void {
    this.isSearched = false;
    this.currentKeyword = '';
    this.loadPage(0);
  }

  searchSanPham(keyword: string): void {
    this.currentKeyword = keyword.trim();
    this.isSearched = this.currentKeyword.length > 0;
    this.loadPage(0);
  }

  goToPage(page: number): void {
    if (!Number.isInteger(page) || page < 0 || page >= this.totalPages || this.isLoading || this.isDeleting) {
      return;
    }
    this.loadPage(page);
  }

  retryPage(): void {
    if (!this.isLoading && !this.isDeleting) {
      this.loadPage(this.page);
    }
  }

  canManagePost(sp: SanPhamListItem): boolean {
    if (!this.authService.isLoggedIn()) {
      return false;
    }
    if (this.authService.isAdmin()) {
      return true;
    }
    const userId = this.authService.getUserId();
    return userId !== null && sp.nguoiDung?.id === userId;
  }

  xoaSanPham(sp: SanPhamListItem): void {
    if (this.isLoading || this.isDeleting) {
      return;
    }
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

    this.isDeleting = true;
    this.deleteSubscription = this.spService.delete(sp.id).subscribe({
      next: () => {
        this.isDeleting = false;
        this.loadPage(this.page, 'Đã xóa bài đăng thành công');
      },
      error: (err) => {
        this.isDeleting = false;
        this.actionError = err?.message ?? 'Xóa bài đăng thất bại';
        this.cdr.detectChanges();
      },
    });
  }

  private loadPage(page: number, successMessage = ''): void {
    this.loadSubscription?.unsubscribe();
    const subscription = new Subscription();
    this.loadSubscription = subscription;
    this.isLoading = true;
    this.actionMessage = '';
    this.actionError = '';

    const request = this.mode === 'my-posts'
      ? this.spService.getMyPostsPage(page, this.pageSize)
      : this.spService.getPage(page, this.pageSize, this.currentKeyword);
    subscription.add(request.subscribe({
      next: (result) => {
        if (result.items.length === 0 && page > 0 && result.totalPages <= page) {
          this.loadPage(Math.max(0, result.totalPages - 1), successMessage);
          return;
        }
        this.danhSach = result.items;
        this.page = result.page;
        this.totalItems = result.totalItems;
        this.totalPages = result.totalPages;
        this.isLoading = false;
        this.actionMessage = successMessage;
        this.cdr.detectChanges();
      },
      error: (err) => {
        this.actionError = err?.message ?? 'Không thể tải danh sách sản phẩm';
        this.page = page;
        this.danhSach = [];
        this.totalItems = 0;
        this.totalPages = 0;
        this.isLoading = false;
        this.cdr.detectChanges();
      },
    }));
  }
}
