import { HttpClient, HttpHeaders } from '@angular/common/http';
import { Injectable } from '@angular/core';
import { catchError, Observable, throwError } from 'rxjs';
import { AuthService } from './auth-service';
import { API_BASE_URL } from '../config/api-config';

@Injectable({
  providedIn: 'root',
})
export class HttpService {
  private readonly baseURL = API_BASE_URL;

  constructor(private http: HttpClient, private authService: AuthService) {}

  get<T>(path: string): Observable<T> {
    return this.http
      .get<T>(`${this.baseURL}/${path}`, this.getHttpOptions())
      .pipe(catchError(this.handleError));
  }

  post<T>(path: string, payload: unknown): Observable<T> {
    return this.http
      .post<T>(`${this.baseURL}/${path}`, payload, this.getHttpOptions())
      .pipe(catchError(this.handleError));
  }

  postFormData<T>(path: string, formData: FormData): Observable<T> {
    return this.http
      .post<T>(`${this.baseURL}/${path}`, formData, { headers: this.getAuthHeaders() })
      .pipe(catchError(this.handleError));
  }

  put<T>(path: string, payload: unknown): Observable<T> {
    return this.http
      .put<T>(`${this.baseURL}/${path}`, payload, this.getHttpOptions())
      .pipe(catchError(this.handleError));
  }

  putFormData<T>(path: string, formData: FormData): Observable<T> {
    return this.http
      .put<T>(`${this.baseURL}/${path}`, formData, { headers: this.getAuthHeaders() })
      .pipe(catchError(this.handleError));
  }

  delete<T>(path: string): Observable<T> {
    return this.http
      .delete<T>(`${this.baseURL}/${path}`, this.getHttpOptions())
      .pipe(catchError(this.handleError));
  }

  private getHttpOptions(): { headers: HttpHeaders } {
    const headers = this.getAuthHeaders().set('Content-Type', 'application/json');

    return { headers };
  }

  private getAuthHeaders(): HttpHeaders {
    let headers = new HttpHeaders();
    const token = this.authService.getToken();
    if (token) {
      headers = headers.set('Authorization', `Bearer ${token}`);
    }
    return headers;
  }

  private handleError = (error: any) => {

    return throwError(() => ({
      status: error.status,
      message: this.getErrorMessage(error),
    }));
  };

  private getErrorMessage(error: any): string {
    if (error.error?.message) {
      return error.error.message;
    }
    if (error.status === 0) {
      return 'Không kết nối được server';
    }
    if (error.status === 401) {
      return 'Bạn cần đăng nhập để thực hiện thao tác này';
    }
    if (error.status === 403) {
      return 'Bạn không có quyền thực hiện thao tác này';
    }
    if (error.status === 404) {
      return 'Không tìm thấy dữ liệu';
    }
    if (error.status === 500) {
      return 'Lỗi server';
    }
    return 'Lỗi không xác định';
  }
}
