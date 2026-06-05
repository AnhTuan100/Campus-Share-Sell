import { isPlatformBrowser } from '@angular/common';
import { HttpClient } from '@angular/common/http';
import { Inject, Injectable, PLATFORM_ID } from '@angular/core';
import { Observable, tap } from 'rxjs';
import { LoginRequest, LoginResponse, RegisterRequest } from '../models/auth-model';
import { API_BASE_URL } from '../config/api-config';

@Injectable({
  providedIn: 'root',
})
export class AuthService {
  private readonly baseURL = API_BASE_URL;

  constructor(
    private http: HttpClient,
    @Inject(PLATFORM_ID) private platformId: object
  ) { }

  login(payload: LoginRequest): Observable<LoginResponse> {
    return this.http
      .post<LoginResponse>(`${this.baseURL}/auth/login`, payload)
      .pipe(tap((response) => this.saveSession(response)));
  }

  register(payload: RegisterRequest): Observable<any> {
    return this.http.post(`${this.baseURL}/auth/register`, payload);
  }

  logout(): void {
    if (!isPlatformBrowser(this.platformId)) {
      return;
    }
    localStorage.removeItem('token');
    localStorage.removeItem('role');
    localStorage.removeItem('userId');
    localStorage.removeItem('taiKhoan');
    localStorage.removeItem('tenNguoiDung');
  }

  getToken(): string {
    return this.getStorageItem('token');
  }

  getRole(): string {
    return this.getStorageItem('role').toUpperCase();
  }

  getUserId(): number | null {
    const rawValue = this.getStorageItem('userId');
    if (!rawValue) {
      return null;
    }
    const parsed = Number(rawValue);
    return Number.isNaN(parsed) ? null : parsed;
  }

  getTenNguoiDung(): string {
    return this.getStorageItem('tenNguoiDung');
  }

  isLoggedIn(): boolean {
    return !!this.getToken();
  }

  isAdmin(): boolean {
    return this.getRole() === 'ADMIN';
  }

  private saveSession(response: LoginResponse): void {
    if (!isPlatformBrowser(this.platformId)) {
      return;
    }
    localStorage.setItem('token', response.token);
    localStorage.setItem('role', response.role);
    localStorage.setItem('userId', String(response.id));
    localStorage.setItem('taiKhoan', response.taiKhoan);
    localStorage.setItem('tenNguoiDung', response.tenNguoiDung);
  }

  private getStorageItem(key: string): string {
    if (!isPlatformBrowser(this.platformId)) {
      return '';
    }
    return localStorage.getItem(key) ?? '';
  }
}
