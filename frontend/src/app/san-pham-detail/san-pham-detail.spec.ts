import { ComponentFixture, TestBed } from '@angular/core/testing';
import { ActivatedRoute, convertToParamMap, Router } from '@angular/router';
import { of } from 'rxjs';
import { vi } from 'vitest';
import { AuthService } from '../services/auth-service';
import { DanhMucService } from '../services/danh-muc-service';
import { GiaoDichService } from '../services/giao-dich-service';
import { PhongChatService } from '../services/phong-chat-service';
import { SanPhamService } from '../services/san-pham-service';

import { SanPhamDetail } from './san-pham-detail';

describe('SanPhamDetail', () => {
  let component: SanPhamDetail;
  let fixture: ComponentFixture<SanPhamDetail>;
  let phongChatService: {
    taoHoacLayPhongChat: ReturnType<typeof vi.fn>;
    layTheoSanPham: ReturnType<typeof vi.fn>;
  };
  let router: { navigate: ReturnType<typeof vi.fn>; navigateByUrl: ReturnType<typeof vi.fn> };

  beforeEach(async () => {
    phongChatService = {
      taoHoacLayPhongChat: vi.fn().mockReturnValue(of({ id: 88 })),
      layTheoSanPham: vi.fn().mockReturnValue(
        of([
          {
            id: 88,
            sanPhamId: 12,
            nguoiMuaId: 44,
            nguoiBanId: 99,
            tenNguoiMua: 'Nguoi mua',
            emailNguoiMua: 'buyer@example.com',
            sdtNguoiMua: '0900000000',
          },
        ])
      ),
    };
    router = {
      navigate: vi.fn(),
      navigateByUrl: vi.fn(),
    };

    await TestBed.configureTestingModule({
      imports: [SanPhamDetail],
      providers: [
        {
          provide: ActivatedRoute,
          useValue: {
            queryParamMap: of(convertToParamMap({})),
            params: of({ id: '12' }),
            snapshot: { queryParamMap: convertToParamMap({}) },
          },
        },
        {
          provide: SanPhamService,
          useValue: {
            getById: vi.fn().mockReturnValue(
              of({
                id: 12,
                tieuDe: 'Sach cu',
                moTa: 'Con tot',
                gia: 10000,
                loai: 'SALE',
                trangThai: 'AVAILABLE',
                hinhAnh: '',
                danhMuc: null,
                nguoiDung: { id: 99, tenNguoiDung: 'Nguoi ban' },
              })
            ),
            update: vi.fn(),
            delete: vi.fn(),
          },
        },
        {
          provide: AuthService,
          useValue: {
            isLoggedIn: () => true,
            isAdmin: () => false,
            getUserId: () => 44,
          },
        },
        { provide: GiaoDichService, useValue: { datHang: vi.fn() } },
        { provide: DanhMucService, useValue: { getAll: vi.fn().mockReturnValue(of([])) } },
        { provide: PhongChatService, useValue: phongChatService },
        { provide: Router, useValue: router },
      ],
    }).compileComponents();

    fixture = TestBed.createComponent(SanPhamDetail);
    component = fixture.componentInstance;
    await fixture.whenStable();
  });

  it('should create', () => {
    expect(component).toBeTruthy();
  });

  it('creates or fetches a room before navigating to chat', () => {
    component.sanPham = {
      id: 12,
      tieuDe: 'Sach cu',
      moTa: 'Con tot',
      gia: 10000,
      loai: 'SALE',
      trangThai: 'AVAILABLE',
      hinhAnh: '',
      danhMuc: null,
      nguoiDung: { id: 99, taiKhoan: 'seller', tenNguoiDung: 'Nguoi ban', sdt: '', email: '', role: 'USER' },
    };

    component.chatVoiNguoiBan();

    expect(phongChatService.taoHoacLayPhongChat).toHaveBeenCalledWith({
      sanPhamId: 12,
      nguoiMuaId: 44,
    });
    expect(router.navigate).toHaveBeenCalledWith(['/chat', 88]);
  });

  it('loads buyer chat rooms for owned products', () => {
    component.sanPham = {
      id: 12,
      tieuDe: 'Sach cu',
      moTa: 'Con tot',
      gia: 10000,
      loai: 'SALE',
      trangThai: 'AVAILABLE',
      hinhAnh: '',
      danhMuc: null,
      nguoiDung: { id: 44, taiKhoan: 'seller', tenNguoiDung: 'Nguoi ban', sdt: '', email: '', role: 'USER' },
    };

    component.loadPhongChatNguoiMua(12);

    expect(phongChatService.layTheoSanPham).toHaveBeenCalledWith(12);
    expect(component.danhSachPhongChatNguoiMua[0].tenNguoiMua).toBe('Nguoi mua');
  });

  it('opens a buyer chat room', () => {
    component.moPhongChat(88);

    expect(router.navigate).toHaveBeenCalledWith(['/chat', 88]);
  });
});
