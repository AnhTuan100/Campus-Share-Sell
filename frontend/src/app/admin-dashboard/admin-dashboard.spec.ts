import { ComponentFixture, TestBed } from '@angular/core/testing';
import { Subject } from 'rxjs';
import { AdminService } from '../services/admin-service';

import { AdminDashboardComponent } from './admin-dashboard';

describe('AdminDashboardComponent', () => {
  let fixture: ComponentFixture<AdminDashboardComponent>;
  let dashboardSubject: Subject<any>;

  beforeEach(async () => {
    dashboardSubject = new Subject<any>();

    await TestBed.configureTestingModule({
      imports: [AdminDashboardComponent],
      providers: [
        {
          provide: AdminService,
          useValue: {
            layThongKeDashboard: () => dashboardSubject.asObservable(),
          },
        },
      ],
    }).compileComponents();

    fixture = TestBed.createComponent(AdminDashboardComponent);
    fixture.detectChanges();
  });

  it('updates the view when dashboard statistics finish loading asynchronously', () => {
    dashboardSubject.next({
      tongNguoiDung: 3,
      tongSanPham: 5,
      tongDanhMuc: 2,
      tongGiaoDich: 4,
    });

    const compiled = fixture.nativeElement as HTMLElement;
    expect(compiled.querySelector('.alert-info')).toBeNull();
    expect(compiled.textContent).toContain('3');
    expect(compiled.textContent).toContain('5');
  });
});
