import { ChangeDetectorRef, Component } from '@angular/core';
import { CommonModule } from '@angular/common';
import { FormsModule } from '@angular/forms';
import { ActivatedRoute, Router, RouterModule } from '@angular/router';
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
    private router: Router,
    route: ActivatedRoute,
    private readonly changeDetector: ChangeDetectorRef
  ) {
    if (route.snapshot.queryParamMap.get('expired') === '1') {
      this.authError = 'Phiên đăng nhập đã hết hạn. Vui lòng đăng nhập lại.';
    }
  }

  login(): void {
    this.isLoading = true;
    this.authMessage = '';
    this.authError = '';

    this.authService.login(this.loginForm).subscribe({
      next: () => {
        this.isLoading = false;
        this.authMessage = 'Đăng nhập thành công!';
        this.changeDetector.markForCheck();
        setTimeout(() => this.router.navigate(['/']), 1000);
      },
      error: (err: any) => {
        this.isLoading = false;
        this.authError = err?.error?.message ?? err?.message ?? 'Đăng nhập thất bại. Vui lòng kiểm tra lại.';
        this.changeDetector.markForCheck();
      },
    });
  }
}
