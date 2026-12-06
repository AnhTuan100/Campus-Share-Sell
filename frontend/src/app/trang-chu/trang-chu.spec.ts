import { ComponentFixture, TestBed } from '@angular/core/testing';
import { By } from '@angular/platform-browser';
import { provideRouter } from '@angular/router';
import { of, Subject } from 'rxjs';
import { vi } from 'vitest';
import { AuthService } from '../services/auth-service';
import { DanhMucService } from '../services/danh-muc-service';
import { SanPhamService } from '../services/san-pham-service';
import { SanPhamList } from '../san-pham-list/san-pham-list';

import { TrangChu } from './trang-chu';

describe('TrangChu', () => {
  let component: TrangChu;
  let fixture: ComponentFixture<TrangChu>;
  let isLoggedIn: boolean;
  let createWithImageSubject: Subject<any>;
  let createWithImage: ReturnType<typeof vi.fn>;

  beforeEach(async () => {
    isLoggedIn = true;
    createWithImageSubject = new Subject<any>();
    createWithImage = vi.fn().mockReturnValue(createWithImageSubject.asObservable());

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
            getPage: () => of({ items: [], page: 0, size: 12, totalItems: 0, totalPages: 0 }),
            getMyPostsPage: () => of({ items: [], page: 0, size: 12, totalItems: 0, totalPages: 0 }),
            getMyPosts: () => of([]),
            search: () => of([]),
            delete: () => of(undefined),
            create: () => of({}),
            createWithImage,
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

  it.each([
    new File(['<svg/>'], 'image.svg', { type: 'image/svg+xml' }),
    new File([new Uint8Array(5 * 1024 * 1024 + 1)], 'large.jpg', { type: 'image/jpeg' }),
    new File([], 'empty.png', { type: 'image/png' }),
  ])('rejects an unsupported, oversized or empty selected image before posting: $name', file => {
    component.chonAnh({ target: { files: [file], value: file.name } } as unknown as Event);
    expect(component.anhDaChon).toBeNull();
    expect(component.postError).not.toBe('');
    component.taoBaiDang();
    expect(createWithImage).not.toHaveBeenCalled();
  });

  it('refreshes the product list after a post is created asynchronously', () => {
    const anh = new File(['du-lieu-anh'], 'casio.jpg', { type: 'image/jpeg' });
    component.createForm = {
      tieuDe: 'May tinh casio',
      moTa: 'Con dung tot',
      gia: 50000,
      loai: 'SALE',
      trangThai: 'AVAILABLE',
      hinhAnh: '',
      danhMuc: null,
    };
    component.danhMucId = 1;
    component.chonAnh({ target: { files: [anh] } } as unknown as Event);

    component.taoBaiDang();
    createWithImageSubject.next({});

    const sanPhamList = fixture.debugElement.query(By.directive(SanPhamList))
      .componentInstance as SanPhamList;

    expect(createWithImage).toHaveBeenCalledWith(
      expect.objectContaining({
        tieuDe: 'May tinh casio',
        danhMuc: { id: 1 },
      }),
      anh
    );
    expect(sanPhamList.reloadTrigger).toBe(1);
  });
});
