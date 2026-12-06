import { Injectable } from '@angular/core';
import { catchError, defer, Observable, throwError } from 'rxjs';
import { AuthService } from './auth-service';

@Injectable({ providedIn: 'root' })
export class HttpService {
  constructor(private authService: AuthService) {}
  get<T>(path: string): Observable<T> { return this.send('GET', path); }
  post<T>(path: string, body: unknown): Observable<T> { return this.send('POST', path, body); }
  put<T>(path: string, body: unknown): Observable<T> { return this.send('PUT', path, body); }
  delete<T>(path: string): Observable<T> { return this.send('DELETE', path); }
  postFormData<T>(path: string, body: FormData): Observable<T> { return this.send('POST', path, body, true); }
  putFormData<T>(path: string, body: FormData): Observable<T> { return this.send('PUT', path, body, true); }
  private send<T>(method: string, path: string, body?: unknown, formData = false): Observable<T> {
    return defer(() => {
      const revision = this.authService.currentRevision();
      const authenticated = this.authService.isLoggedIn();
      return this.authService.request<T>(method, path, body, formData).pipe(catchError(error => {
        if (error.status === 401 && authenticated && revision === this.authService.currentRevision()) {
          this.authService.expireSession();
        }
        return throwError(() => ({ status: error.status, message: this.message(error) }));
      }));
    });
  }
  private message(error: { status: number; error?: { message?: string } }): string {
    if (error.error?.message) return error.error.message;
    const messages: Record<number, string> = {
      0: 'Không kết nối được server', 401: 'Bạn cần đăng nhập để thực hiện thao tác này',
      403: 'Bạn không có quyền thực hiện thao tác này', 404: 'Không tìm thấy dữ liệu', 500: 'Lỗi server',
    };
    return messages[error.status] ?? 'Lỗi không xác định';
  }
}
