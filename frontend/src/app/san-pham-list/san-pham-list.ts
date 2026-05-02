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

  constructor(private spService: SanPhamService, private route: ActivatedRoute, private cdr: ChangeDetectorRef) { }

  ngOnInit(): void {
    // Lấy dữ liệu từ Service khi component được sinh ra
    this.spService.getAllSanPham().subscribe({
      next: (data) => {
        this.danhSach = data;
        this.cdr.detectChanges();
        console.log('Dữ liệu đã cập nhật tự động:', data);
      },
      error: (err) => console.error('Lỗi lấy danh sách:', err)
    });

    this.route.params.subscribe(params => {
      const catId = params['id'];
      if (catId) {
        // Nếu có ID danh mục -> Lọc
        this.spService.getByDanhMuc(catId).subscribe({
          next: (data) => {
            this.danhSach = data;
            this.cdr.detectChanges();
            console.log('Dữ liệu đã cập nhật tự động:', data);
          },
          error: (err) => console.error('Lỗi lọc danh mục:', err)
        });
      } else {
        // Nếu không có ID -> Lấy tất cả
        this.spService.getAllSanPham().subscribe({
          next: (data) => {
            this.danhSach = data;
            this.cdr.detectChanges();
            console.log('Dữ liệu đã cập nhật tự động:', data);
          },
          error: (err) => console.error('Lỗi lấy danh sách:', err)
        });
      }
    });
  }
}
