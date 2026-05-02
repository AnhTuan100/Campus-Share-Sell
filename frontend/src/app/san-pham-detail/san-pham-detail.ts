import { ChangeDetectorRef, Component, OnInit } from '@angular/core';
import { ActivatedRoute } from '@angular/router';
import { SanPhamService } from '../services/san-pham-service';
import { SanPham } from '../models/san-pham-model';
import { CommonModule, Location } from '@angular/common';

@Component({
  selector: 'app-san-pham-detail',
  imports: [CommonModule],
  templateUrl: './san-pham-detail.html',
  styleUrl: './san-pham-detail.css',
})
export class SanPhamDetail implements OnInit {
  sanPham?: SanPham;
  constructor(private route: ActivatedRoute, private spService: SanPhamService, private cdr: ChangeDetectorRef, private location: Location) { }

  ngOnInit(): void {
    this.route.params.subscribe(params => {
      const id = Number(params['id']); // Lấy ID mới nhất từ URL

      this.sanPham = undefined;

      if (id) {
        // Mỗi khi ID thay đổi, hàm này sẽ tự động gọi lại API
        this.spService.getById(id).subscribe({
          next: (data) => {
            this.sanPham = data;
            this.cdr.detectChanges();
            console.log('Dữ liệu đã cập nhật tự động:', data);
          },
          error: (err) => console.error('Lỗi lấy chi tiết:', err)
        });
      }
    });
  }
  goBack(): void {
    this.location.back();
  }
}
