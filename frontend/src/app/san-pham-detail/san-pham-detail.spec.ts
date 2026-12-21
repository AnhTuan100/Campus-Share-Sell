import { ComponentFixture, TestBed } from '@angular/core/testing';
import { ActivatedRoute, convertToParamMap, Router } from '@angular/router';
import { of, Subject } from 'rxjs';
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
  let sanPhamService: {
    getById: ReturnType<typeof vi.fn>;
    update: ReturnType<typeof vi.fn>;
    updateWithImage: ReturnType<typeof vi.fn>;
    delete: ReturnType<typeof vi.fn>;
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
            tenNguoiMua: 'Người mua',
          },
        ])
      ),
    };
    router = {
      navigate: vi.fn(),
      navigateByUrl: vi.fn(),
    };
    sanPhamService = {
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
          nguoiDung: { id: 99, tenNguoiDung: 'Người bán' },
        })
      ),
      update: vi.fn(),
      updateWithImage: vi.fn(),
      delete: vi.fn(),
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
          useValue: sanPhamService,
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

  afterEach(() => {
    fixture.destroy();
    vi.useRealTimers();
  });

  it('uses a local placeholder once when the image host fails', () => {
    const image = fixture.nativeElement.querySelector('img') as HTMLImageElement;
    image.src = 'https://example.invalid/missing.png';
    image.dispatchEvent(new Event('error'));
    expect(image.getAttribute('src')).toBe('/assets/images/default-product.svg');
    const update = vi.spyOn(image, 'setAttribute');
    image.dispatchEvent(new Event('error'));
    expect(update).not.toHaveBeenCalledWith('src', '/assets/images/default-product.svg');
  });

  it('should create', () => {
    expect(component).toBeTruthy();
  });

  it('does not silently save an edit after rejecting the selected replacement image', () => {
    component.sanPham!.nguoiDung!.id = 44;
    component.batDauChinhSua();
    const invalid = new File(['<svg/>'], 'image.svg', { type: 'image/svg+xml' });
    component.chonAnhMoi({ target: { files: [invalid], value: invalid.name } } as unknown as Event);
    expect(component.anhMoi).toBeNull();
    expect(component.actionError).toContain('JPEG');
    component.luuChinhSua();
    expect(sanPhamService.updateWithImage).not.toHaveBeenCalled();
    expect(sanPhamService.update).not.toHaveBeenCalled();
    component.boAnhMoi();
    sanPhamService.update.mockReturnValue(of(component.sanPham));
    component.luuChinhSua();
    expect(sanPhamService.update).toHaveBeenCalled();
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
      nguoiDung: { id: 99, tenNguoiDung: 'Người bán' },
    };

    component.chatVoiNguoiBan();

    expect(phongChatService.taoHoacLayPhongChat).toHaveBeenCalledWith({
      sanPhamId: 12,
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
      nguoiDung: { id: 44, tenNguoiDung: 'Người bán' },
    };

    component.loadPhongChatNguoiMua(12);

    expect(phongChatService.layTheoSanPham).toHaveBeenCalledWith(12);
    expect(component.danhSachPhongChatNguoiMua[0].tenNguoiMua).toBe('Người mua');
  });

  it('triggers view update as soon as buyer chat rooms load for the owner', () => {
    component.sanPham = {
      id: 12,
      tieuDe: 'Sach cu',
      moTa: 'Con tot',
      gia: 10000,
      loai: 'SALE',
      trangThai: 'AVAILABLE',
      hinhAnh: '',
      danhMuc: null,
      nguoiDung: { id: 44, tenNguoiDung: 'Người bán' },
    };
    const detectChanges = vi.spyOn(component['cdr'], 'detectChanges');

    component.loadPhongChatNguoiMua(12);

    expect(detectChanges).toHaveBeenCalled();
  });

  it('refreshes buyer chat rooms while the owner is viewing the product detail', () => {
    vi.useFakeTimers();
    sanPhamService.getById.mockReturnValue(
      of({
        id: 12,
        tieuDe: 'Sach cu',
        moTa: 'Con tot',
        gia: 10000,
        loai: 'SALE',
        trangThai: 'AVAILABLE',
        hinhAnh: '',
        danhMuc: null,
        nguoiDung: { id: 44, tenNguoiDung: 'Người bán' },
      })
    );

    component.loadById(12);
    vi.advanceTimersByTime(5000);

    expect(phongChatService.layTheoSanPham).toHaveBeenCalledTimes(2);
    expect(phongChatService.layTheoSanPham).toHaveBeenLastCalledWith(12);
  });

  it('opens a buyer chat room', () => {
    component.moPhongChat(88);

    expect(router.navigate).toHaveBeenCalledWith(['/chat', 88]);
  });

  it('updates the product with a new image file when one is selected', () => {
    const updateSubject = new Subject<any>();
    sanPhamService.updateWithImage.mockReturnValue(updateSubject.asObservable());
    component.sanPham = {
      id: 12,
      tieuDe: 'Sach cu',
      moTa: 'Con tot',
      gia: 10000,
      loai: 'SALE',
      trangThai: 'AVAILABLE',
      hinhAnh: 'https://example.com/cu.jpg',
      danhMuc: { id: 1 },
      nguoiDung: { id: 44, tenNguoiDung: 'Người bán' },
    };
    component.batDauChinhSua();
    const anhMoi = new File(['du-lieu-anh-moi'], 'anh-moi.jpg', { type: 'image/jpeg' });

    component.chonAnhMoi({ target: { files: [anhMoi] } } as unknown as Event);
    component.luuChinhSua();
    updateSubject.next(component.sanPham);

    expect(sanPhamService.updateWithImage).toHaveBeenCalledWith(12, component.editPayload, anhMoi);
    expect(sanPhamService.update).not.toHaveBeenCalled();
  });
});
