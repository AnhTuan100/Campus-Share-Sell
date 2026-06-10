import { CommonModule } from '@angular/common';
import { ChangeDetectorRef, Component, OnInit } from '@angular/core';
import { AdminDashboard } from '../models/admin-model';
import { AdminService } from '../services/admin-service';

@Component({
  selector: 'app-admin-dashboard',
  standalone: true,
  imports: [CommonModule],
  templateUrl: './admin-dashboard.html',
  styleUrl: './admin-dashboard.css',
})
export class AdminDashboardComponent implements OnInit {
  thongKe?: AdminDashboard;
  isLoading = false;
  errorMessage = '';

  constructor(
    private adminService: AdminService,
    private cdr: ChangeDetectorRef
  ) {}

  ngOnInit(): void {
    this.taiThongKe();
  }

  taiThongKe(): void {
    this.isLoading = true;
    this.errorMessage = '';

    this.adminService.layThongKeDashboard().subscribe({
      next: (thongKe) => {
        this.thongKe = thongKe;
        this.isLoading = false;
        this.cdr.detectChanges();
      },
      error: (err) => {
        this.errorMessage = err?.message ?? 'Không tải được thống kê admin';
        this.isLoading = false;
        this.cdr.detectChanges();
      },
    });
  }
}
