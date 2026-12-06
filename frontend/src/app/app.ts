import { Component, Inject, PLATFORM_ID, signal } from '@angular/core';
import { Router, RouterModule } from '@angular/router';
import { CommonModule, isPlatformBrowser } from '@angular/common';
import { AuthService } from './services/auth-service';

@Component({
  selector: 'app-root',
  standalone: true,
  imports: [CommonModule, RouterModule],
  templateUrl: './app.html',
  styleUrl: './app.css'
})
export class App {
  protected readonly title = signal('frontend');
  readonly menuOpen = signal(false);
  readonly logoutError = signal('');
  isBrowser = false;

  constructor(
    private authService: AuthService,
    private router: Router,
    @Inject(PLATFORM_ID) private platformId: object
  ) {
    this.isBrowser = isPlatformBrowser(this.platformId);
  }

  isLoggedIn(): boolean {
    return this.authService.isLoggedIn();
  }

  getTenNguoiDung(): string {
    return this.authService.getTenNguoiDung();
  }

  isAdmin(): boolean {
    return this.authService.isAdmin();
  }

  logout(): void {
    this.logoutError.set('');
    this.authService.logout().subscribe({
      next: () => { void this.router.navigate(['/login']); },
      error: () => this.logoutError.set('Chưa đăng xuất được khỏi máy chủ. Vui lòng thử lại.'),
    });
  }
}
