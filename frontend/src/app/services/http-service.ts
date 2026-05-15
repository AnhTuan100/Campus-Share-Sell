import { HttpClient, HttpHeaders } from '@angular/common/http';
import { Injectable } from '@angular/core';
import { catchError, Observable, throwError } from 'rxjs';
import { SanPham } from '../models/san-pham-model';
import { AuthService } from './auth-service';

@Injectable({
  providedIn: 'root',
})
export class HttpService {
  private readonly baseURL = 'http://localhost:8080/api';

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

  put<T>(path: string, payload: unknown): Observable<T> {
    return this.http
      .put<T>(`${this.baseURL}/${path}`, payload, this.getHttpOptions())
      .pipe(catchError(this.handleError));
  }

  delete<T>(path: string): Observable<T> {
    return this.http
      .delete<T>(`${this.baseURL}/${path}`, this.getHttpOptions())
      .pipe(catchError(this.handleError));
  }

  searchSanPham(keyword: string): Observable<SanPham[]> {
    return this.http
      .get<SanPham[]>(
        `${this.baseURL}/san-pham/search?keyword=${encodeURIComponent(keyword)}`,
        this.getHttpOptions()
      )
      .pipe(catchError(this.handleError));
  }

  private getHttpOptions(): { headers: HttpHeaders } {
    let headers = new HttpHeaders({
      'Content-Type': 'application/json',
    });

    const token = this.authService.getToken();
    if (token) {
      headers = headers.set('Authorization', `Bearer ${token}`);
    }

    return { headers };
  }

  private handleError = (error: any) => {
    console.error('API Error:', error);

    return throwError(() => ({
      status: error.status,
      message: this.getErrorMessage(error),
    }));
  };

  private getErrorMessage(error: any): string {
    if (error.status === 0) {
      return 'Khong ket noi duoc server';
    }
    if (error.status === 401) {
      return 'Ban can dang nhap de thuc hien thao tac nay';
    }
    if (error.status === 403) {
      return 'Ban khong co quyen thuc hien thao tac nay';
    }
    if (error.status === 404) {
      return 'Khong tim thay du lieu';
    }
    if (error.status === 500) {
      return 'Loi server';
    }
    return 'Loi khong xac dinh';
  }
}
