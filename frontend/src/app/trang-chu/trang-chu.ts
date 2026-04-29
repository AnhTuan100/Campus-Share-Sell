import { Component, OnInit } from '@angular/core';
import { CommonModule } from '@angular/common';
import { SanPhamList } from "../san-pham-list/san-pham-list";

@Component({
  selector: 'app-trang-chu',
  standalone: true,
  imports: [CommonModule, SanPhamList],
  templateUrl: './trang-chu.html',
  styleUrl: './trang-chu.css',
})
export class TrangChu {

}
