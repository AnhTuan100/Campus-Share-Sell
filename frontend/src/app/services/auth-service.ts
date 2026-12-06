import { isPlatformBrowser } from '@angular/common';
import { HttpClient, HttpHeaders } from '@angular/common/http';
import { Inject, Injectable, OnDestroy, Optional, PLATFORM_ID, signal } from '@angular/core';
import { Router } from '@angular/router';
import { catchError, firstValueFrom, Observable, of, switchMap, tap, throwError } from 'rxjs';
import { LoginRequest, LoginResponse, RegisterRequest } from '../models/auth-model';
import { API_BASE_URL, API_BASE_URL_TOKEN } from '../config/api-config';

@Injectable({ providedIn: 'root' })
export class AuthService implements OnDestroy {
  private readonly session = signal<LoginResponse | null>(null);
  private readonly revision = signal(0);
  private expiryTimer?: ReturnType<typeof setTimeout>;
  private csrf = '';
  constructor(private http: HttpClient, @Inject(PLATFORM_ID) private platformId: object | string,
    @Optional() private router: Router | null,
    @Inject(API_BASE_URL_TOKEN) private readonly baseURL: string = API_BASE_URL) {
    if (isPlatformBrowser(platformId)) {
      // Remove credentials left by older releases; never restore identity from browser storage.
      for (const key of ['token', 'role', 'userId', 'taiKhoan', 'tenNguoiDung']) localStorage.removeItem(key);
    }
  }
  async restoreSession(): Promise<void> {
    if (!isPlatformBrowser(this.platformId)) return;
    const revision = this.revision();
    await firstValueFrom(this.http.get<LoginResponse>(`${this.baseURL}/auth/session`,
      { withCredentials: true, transferCache: false }).pipe(
      tap(session => { if (revision === this.revision()) this.saveSession(session); }),
      catchError(() => of(null))));
  }
  request<T>(method: string, path: string, body?: unknown, formData = false): Observable<T> {
    const safe = ['GET', 'HEAD', 'OPTIONS'].includes(method);
    const send = (csrf: string) => this.http.request<T>(method, `${this.baseURL}/${path}`, {
      body, withCredentials: true, transferCache: false,
      headers: new HttpHeaders({ ...(safe || !csrf ? {} : { 'X-XSRF-TOKEN': csrf }),
        ...(formData || body === undefined ? {} : { 'Content-Type': 'application/json' }) })
    });
    if (safe) return send('');
    return this.csrfToken().pipe(switchMap(send), catchError(error => {
      if (error.status !== 403 || error.error?.code !== 'CSRF_INVALID') return throwError(() => error);
      this.csrf = '';
      return this.csrfToken().pipe(switchMap(send)); // CSRF rejection occurs before the mutation; retry once only.
    }));
  }
  private csrfToken(): Observable<string> {
    if (this.csrf) return of(this.csrf);
    return this.http.get<{ token: string }>(`${this.baseURL}/auth/csrf`,
      { withCredentials: true, transferCache: false }).pipe(
      tap(result => this.csrf = result.token), switchMap(result => of(result.token)));
  }
  login(payload: LoginRequest): Observable<LoginResponse> {
    return this.request<LoginResponse>('POST', 'auth/login', payload).pipe(tap(result => this.saveSession(result)));
  }
  register(payload: RegisterRequest): Observable<unknown> { return this.request('POST', 'auth/register', payload); }
  logout(): Observable<void> {
    return this.request<void>('POST', 'auth/logout', {}).pipe(tap(() => this.clearSession()));
  }
  ngOnDestroy(): void { clearTimeout(this.expiryTimer); }
  currentRevision(): number { return this.revision(); }
  expireSession(): void {
    this.clearSession();
    void this.router?.navigate(['/login'], { queryParams: { expired: 1 } });
  }
  private clearSession(): void {
    clearTimeout(this.expiryTimer); this.session.set(null); this.csrf = ''; this.revision.update(value => value + 1);
  }
  private saveSession(session: LoginResponse): void {
    if (!Number.isSafeInteger(session.expiresAt) || session.expiresAt <= Date.now()) throw new Error('Phiên đăng nhập không hợp lệ');
    this.session.set(session); this.revision.update(value => value + 1);
    clearTimeout(this.expiryTimer);
    this.expiryTimer = setTimeout(() => this.expireSession(), Math.min(session.expiresAt - Date.now(), 2147483647));
  }
  isLoggedIn(): boolean {
    const session = this.session();
    return !!session && session.expiresAt > Date.now();
  }
  getRole(): string { return this.isLoggedIn() ? this.session()!.role.toUpperCase() : ''; }
  isAdmin(): boolean { return this.getRole() === 'ADMIN'; }
  getUserId(): number | null { return this.isLoggedIn() ? this.session()!.id : null; }
  getTenNguoiDung(): string { return this.isLoggedIn() ? this.session()!.tenNguoiDung : ''; }
  updateDisplayName(name: string): void {
    this.session.update(session => session ? { ...session, tenNguoiDung: name } : null);
  }
}
