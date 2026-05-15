import { Component } from '@angular/core';
import { CommonModule } from '@angular/common';
import { FormsModule } from '@angular/forms';
import { Router, RouterModule } from '@angular/router';
import { RegisterRequest } from '../models/auth-model';
import { AuthService } from '../services/auth-service';

@Component({
  selector: 'app-register',
  standalone: true,
  imports: [CommonModule, FormsModule, RouterModule],
  templateUrl: './register.html',
  styleUrl: './register.css',
})
export class Register {
  isLoading = false;
  authMessage = '';
  authError = '';

  registerForm: RegisterRequest = {
    taiKhoan: '',
    matKhau: '',
    tenNguoiDung: '',
    sdt: '',
    email: '',
  };

  constructor(
    private authService: AuthService,
    private router: Router
  ) { }

  register(): void {
    this.isLoading = true;
    this.authMessage = '';
    this.authError = '';

    this.authService.register(this.registerForm).subscribe({
      next: () => {
        this.isLoading = false;
        this.authMessage = 'Đăng ký thành công! Đang chuyển hướng...';
        setTimeout(() => this.router.navigate(['/login']), 1500);
      },
      error: (err: any) => {
        this.isLoading = false;
        this.authError = err?.error?.message ?? err?.message ?? 'Đăng ký thất bại. Vui lòng thử lại.';
      },
    });
  }
}
