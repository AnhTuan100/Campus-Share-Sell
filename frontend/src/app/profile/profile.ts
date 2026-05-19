import { Component, OnInit } from '@angular/core';
import { CommonModule, Location } from '@angular/common';
import { Router } from '@angular/router';
import { FormsModule } from '@angular/forms';
import { AuthService } from '../services/auth-service';
import { HttpService } from '../services/http-service';
import { NguoiDungSanPham } from '../models/san-pham-model';
import { SanPhamList } from '../san-pham-list/san-pham-list';

@Component({
  selector: 'app-profile',
  standalone: true,
  imports: [CommonModule, FormsModule, SanPhamList],
  templateUrl: './profile.html',
  styleUrl: './profile.css',
})
export class Profile implements OnInit {
  user: NguoiDungSanPham | null = null;
  error = '';
  successMessage = '';
  isEditing = false;
  isSubmitting = false;

  editForm: any = {
    tenNguoiDung: '',
    sdt: '',
    email: ''
  };

  constructor(
    private httpService: HttpService,
    private authService: AuthService,
    private router: Router,
    private location: Location
  ) { }

  ngOnInit(): void {
    if (!this.authService.isLoggedIn()) {
      this.router.navigate(['/login']);
      return;
    }
    this.loadProfile();
  }

  loadProfile(): void {
    this.httpService.get<NguoiDungSanPham>('user/profile').subscribe({
      next: (data) => {
        this.user = data;
      },
      error: (err) => {
        this.error = 'Không tải được thông tin cá nhân';
      }
    });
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

  saveProfile(): void {
    this.isSubmitting = true;
    this.error = '';
    this.successMessage = '';
    
    this.httpService.put<NguoiDungSanPham>('user/profile', this.editForm).subscribe({
      next: (data) => {
        this.user = data;
        this.isEditing = false;
        this.isSubmitting = false;
        this.successMessage = 'Cập nhật thông tin thành công!';
        
        if (typeof window !== 'undefined') {
          localStorage.setItem('tenNguoiDung', data.tenNguoiDung);
        }
      },
      error: (err) => {
        this.isSubmitting = false;
        this.error = err?.message || 'Lỗi khi cập nhật thông tin';
      }
    });
  }
}
