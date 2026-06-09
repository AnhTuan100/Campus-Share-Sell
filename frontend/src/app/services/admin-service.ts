import { Injectable } from '@angular/core';
import { Observable } from 'rxjs';
import { AdminDashboard } from '../models/admin-model';
import { HttpService } from './http-service';

@Injectable({
  providedIn: 'root',
})
export class AdminService {
  constructor(private http: HttpService) {}

  layThongKeDashboard(): Observable<AdminDashboard> {
    return this.http.get<AdminDashboard>('admin/dashboard');
  }
}
