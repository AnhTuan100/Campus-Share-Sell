import { ComponentFixture, TestBed } from '@angular/core/testing';
import { By } from '@angular/platform-browser';
import { provideRouter } from '@angular/router';
import { of, Subject } from 'rxjs';
import { AuthService } from '../services/auth-service';
import { DanhMucService } from '../services/danh-muc-service';
import { SanPhamService } from '../services/san-pham-service';
import { SanPhamList } from '../san-pham-list/san-pham-list';

import { TrangChu } from './trang-chu';

describe('TrangChu', () => {
  let component: TrangChu;
  let fixture: ComponentFixture<TrangChu>;
  let isLoggedIn: boolean;
  let createSubject: Subject<any>;

  beforeEach(async () => {
    isLoggedIn = true;
    createSubject = new Subject<any>();

    await TestBed.configureTestingModule({
      imports: [TrangChu],
      providers: [
        provideRouter([]),
        {
          provide: AuthService,
          useValue: {
            isLoggedIn: () => isLoggedIn,
            getRole: () => '',
            getTenNguoiDung: () => '',
            logout: () => undefined,
            isAdmin: () => false,
            getUserId: () => null,
          },
        },
        {
          provide: DanhMucService,
          useValue: {
            getAll: () => of([]),
          },
        },
        {
          provide: SanPhamService,
          useValue: {
            getAllSanPham: () => of([]),
            getMyPosts: () => of([]),
            search: () => of([]),
            delete: () => of(undefined),
            create: () => createSubject.asObservable(),
          },
        },
      ],
    }).compileComponents();

    fixture = TestBed.createComponent(TrangChu);
    component = fixture.componentInstance;
    fixture.detectChanges();
    await fixture.whenStable();
  });

  it('should create', () => {
    expect(component).toBeTruthy();
  });

  it('refreshes the product list after a post is created asynchronously', () => {
    component.createForm = {
      tieuDe: 'May tinh casio',
      moTa: 'Con dung tot',
      gia: 50000,
      loai: 'SALE',
      trangThai: 'AVAILABLE',
      hinhAnh: 'https://example.com/casio.jpg',
      danhMuc: null,
    };
    component.danhMucId = 1;

    component.taoBaiDang();
    createSubject.next({});

    const sanPhamList = fixture.debugElement.query(By.directive(SanPhamList))
      .componentInstance as SanPhamList;

    expect(sanPhamList.reloadTrigger).toBe(1);
  });
});
