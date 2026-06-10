import { ComponentFixture, TestBed } from '@angular/core/testing';
import { provideRouter } from '@angular/router';
import { of } from 'rxjs';
import { vi } from 'vitest';
import { AuthService } from '../services/auth-service';
import { SanPhamService } from '../services/san-pham-service';
import { SanPhamList } from './san-pham-list';

describe('SanPhamList', () => {
  let component: SanPhamList;
  let fixture: ComponentFixture<SanPhamList>;
  let sanPhamService: {
    getAllSanPham: ReturnType<typeof vi.fn>;
    getMyPosts: ReturnType<typeof vi.fn>;
    search: ReturnType<typeof vi.fn>;
    delete: ReturnType<typeof vi.fn>;
  };

  beforeEach(async () => {
    sanPhamService = {
      getAllSanPham: vi.fn()
        .mockReturnValueOnce(of([
          {
            id: 1,
            tieuDe: 'Sách Toán',
            moTa: '',
            gia: 50000,
            loai: 'SALE',
            trangThai: 'AVAILABLE',
            hinhAnh: '',
            nguoiDung: { id: 10 },
            danhMuc: null,
          },
        ]))
        .mockReturnValueOnce(of([])),
      getMyPosts: vi.fn().mockReturnValue(of([])),
      search: vi.fn().mockReturnValue(of([])),
      delete: vi.fn().mockReturnValue(of(undefined)),
    };

    await TestBed.configureTestingModule({
      imports: [SanPhamList],
      providers: [
        provideRouter([]),
        { provide: SanPhamService, useValue: sanPhamService },
        {
          provide: AuthService,
          useValue: {
            isLoggedIn: () => true,
            isAdmin: () => false,
            getUserId: () => 10,
          },
        },
      ],
    }).compileComponents();

    fixture = TestBed.createComponent(SanPhamList);
    component = fixture.componentInstance;
    fixture.detectChanges();
  });

  afterEach(() => {
    vi.unstubAllGlobals();
  });

  it('should create', () => {
    expect(component).toBeTruthy();
  });

  it('reloads the current list after deleting a post', () => {
    vi.stubGlobal('confirm', () => true);
    const sanPham = component.danhSach[0];

    component.xoaSanPham(sanPham);

    expect(sanPhamService.delete).toHaveBeenCalledWith(1);
    expect(sanPhamService.getAllSanPham).toHaveBeenCalledTimes(2);
    expect(component.danhSach).toEqual([]);
    expect(component.actionMessage).toBe('Đã xóa bài đăng thành công');
  });
});
