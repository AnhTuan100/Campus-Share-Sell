import { Component } from '@angular/core';
import { CommonModule } from '@angular/common';
import { FormsModule } from '@angular/forms';
import { Router, RouterModule } from '@angular/router';
import { LoginRequest } from '../models/auth-model';
import { AuthService } from '../services/auth-service';

@Component({
  selector: 'app-login',
  standalone: true,
  imports: [CommonModule, FormsModule, RouterModule],
  templateUrl: './login.html',
  styleUrl: './login.css',
})
export class Login {
  isLoading = false;
  authMessage = '';
  authError = '';

  loginForm: LoginRequest = {
    taiKhoan: '',
    matKhau: '',
  };

  constructor(
    private authService: AuthService,
    private router: Router
  ) { }

  login(): void {
    this.isLoading = true;
    this.authMessage = '';
    this.authError = '';

    this.authService.login(this.loginForm).subscribe({
      next: () => {
        this.isLoading = false;
        this.authMessage = 'Đăng nhập thành công!';
        setTimeout(() => this.router.navigate(['/']), 1000);
      },
      error: (err: any) => {
        this.isLoading = false;
        this.authError = err?.error?.message ?? err?.message ?? 'Đăng nhập thất bại. Vui lòng kiểm tra lại.';
      },
    });
  }
}
