import { Component, OnInit } from '@angular/core';
import { SanPhamService } from '../services/san-pham-service';
import { SanPham } from '../models/san-pham-model';
import { CommonModule } from '@angular/common';

@Component({
  selector: 'app-trang-chu',
  standalone: true,
  imports: [CommonModule],
  templateUrl: './trang-chu.html',
  styleUrl: './trang-chu.css',
})
export class TrangChu implements OnInit {
  danhSach: SanPham[] = [];

  constructor(private spService: SanPhamService) { }

  ngOnInit(): void {
    this.spService.getAllSanPham().subscribe((data) => {
      this.danhSach = data;
    });
  }
}
