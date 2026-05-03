import { HttpClient, HttpHeaders } from '@angular/common/http';
import { Injectable } from '@angular/core';
import { catchError, Observable, throwError } from 'rxjs';
import { SanPham } from '../models/san-pham-model';

@Injectable({
  providedIn: 'root',
})
export class HttpService {
  private readonly baseURL = 'http://localhost:8080/api';
  private httpOptions = {
    headers: new HttpHeaders({
      'Content-Type': 'application/json'
    })
  }

  constructor(private http: HttpClient) { }

  get<T>(path: string): Observable<T> {
    return this.http.get<T>(`${this.baseURL}/${path}`, this.httpOptions).pipe(
      catchError(this.handleError)
    );
  }

  searchSanPham(keyword: string): Observable<SanPham[]> {
    return this.http.get<SanPham[]>(`${this.baseURL}/san-pham/search?keyword=${encodeURIComponent(keyword)}`, this.httpOptions).pipe(
      catchError(this.handleError)
    );
  }

  private handleError(error: any) {
    console.error('API Error:', error);

    return throwError(() => ({
      status: error.status,
      message: this.getErrorMessage(error)
    }));
  }

  private getErrorMessage(error: any): string {
    if (error.status === 0) {
      return 'Không kết nối được server';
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
