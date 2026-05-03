import { ChangeDetectorRef, Component, OnInit } from '@angular/core';
import { SanPhamService } from '../services/san-pham-service';
import { SanPham } from '../models/san-pham-model';
import { CommonModule } from '@angular/common';
import { ActivatedRoute, RouterModule } from '@angular/router';

@Component({
  selector: 'app-san-pham-list',
  imports: [CommonModule, RouterModule],
  templateUrl: './san-pham-list.html',
  styleUrl: './san-pham-list.css',
})
export class SanPhamList implements OnInit {
  danhSach: SanPham[] = [];
  isLoading = false;
  isSearched = false;

  constructor(private spService: SanPhamService, private route: ActivatedRoute, private cdr: ChangeDetectorRef) { }

  ngOnInit(): void {
    this.spService.getAllSanPham().subscribe({
      next: (data) => {
        this.danhSach = data;
        this.cdr.detectChanges();
        console.log('Dữ liệu đã cập nhật:', data);
      },
      error: (err) => console.error('Lỗi lấy danh sách:', err)
    });
  }
  searchSanPham(keyword: string): void {
    this.isLoading = true;

    this.spService.search(keyword).subscribe({
      next: (data) => {
        this.danhSach = data;
        this.isLoading = false;
        this.isSearched = true;
        this.cdr.detectChanges();
      },
      error: (err) => {
        console.error('Lỗi tìm kiếm:', err);
        this.isLoading = false;
        this.isSearched = true;
      }
    });
  }
}
