import { ComponentFixture, TestBed } from '@angular/core/testing';
import { provideRouter } from '@angular/router';
import { of, Subject, throwError } from 'rxjs';
import { vi } from 'vitest';
import { AuthService } from '../services/auth-service';
import { SanPhamService } from '../services/san-pham-service';
import { SanPhamList } from './san-pham-list';
import { SanPhamListItem, SanPhamPage } from '../models/san-pham-model';

const product: SanPhamListItem = {
  id: 1, tieuDe: 'Sách Toán', moTa: '', gia: 50000, loai: 'SALE',
  trangThai: 'AVAILABLE', hinhAnh: '', nguoiDung: { id: 10, tenNguoiDung: 'Seller' }, danhMuc: null,
};

function productPage(items: SanPhamListItem[], page = 0, totalItems = 25): SanPhamPage {
  return { items, page, size: 12, totalItems, totalPages: Math.ceil(totalItems / 12) };
}

describe('SanPhamList', () => {
  let component: SanPhamList;
  let fixture: ComponentFixture<SanPhamList>;
  let sanPhamService: {
    getPage: ReturnType<typeof vi.fn>;
    getMyPostsPage: ReturnType<typeof vi.fn>;
    getAllSanPham: ReturnType<typeof vi.fn>;
    getMyPosts: ReturnType<typeof vi.fn>;
    search: ReturnType<typeof vi.fn>;
    delete: ReturnType<typeof vi.fn>;
  };

  beforeEach(async () => {
    sanPhamService = {
      getPage: vi.fn().mockReturnValue(of(productPage([product]))),
      getMyPostsPage: vi.fn().mockReturnValue(of(productPage([], 0, 0))),
      getAllSanPham: vi.fn().mockReturnValue(of([])),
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
    fixture.destroy();
    vi.unstubAllGlobals();
  });

  it('should create', () => {
    expect(component).toBeTruthy();
  });

  it('reloads the current list after deleting a post', () => {
    vi.stubGlobal('confirm', () => true);
    const sanPham = component.danhSach[0];
    sanPhamService.getPage.mockReturnValueOnce(of(productPage([], 0, 0)));

    component.xoaSanPham(sanPham);

    expect(sanPhamService.delete).toHaveBeenCalledWith(1);
    expect(sanPhamService.getPage).toHaveBeenCalledTimes(2);
    expect(component.danhSach).toEqual([]);
    expect(component.actionMessage).toBe('Đã xóa bài đăng thành công');
  });

  it('loads a bounded page instead of the entire catalog', () => {
    expect(sanPhamService.getPage).toHaveBeenCalledWith(0, 12, '');
    expect(sanPhamService.getAllSanPham).not.toHaveBeenCalled();
    expect(component.totalPages).toBe(3);
    const buttons = fixture.nativeElement.querySelectorAll('nav[aria-label="Phân trang sản phẩm"] button');
    expect(buttons[0].disabled).toBe(true);
    expect(buttons[1].disabled).toBe(false);
  });

  it('moves to the next page through the visible pagination control', () => {
    sanPhamService.getPage.mockReturnValueOnce(of(productPage([product], 1)));
    const buttons = fixture.nativeElement.querySelectorAll('nav[aria-label="Phân trang sản phẩm"] button');
    buttons[1].click();
    fixture.detectChanges();
    expect(sanPhamService.getPage).toHaveBeenLastCalledWith(1, 12, '');
    expect(component.page).toBe(1);
    expect(fixture.nativeElement.textContent).toContain('Trang 2/3');
  });

  it('resets a new search to page zero and preserves its keyword on next pages', () => {
    sanPhamService.getPage.mockReturnValueOnce(of(productPage([product], 1)));
    component.goToPage(1);
    sanPhamService.getPage.mockReturnValueOnce(of(productPage([product], 0)));
    component.searchSanPham('  Sách  ');
    expect(sanPhamService.getPage).toHaveBeenLastCalledWith(0, 12, 'Sách');
    sanPhamService.getPage.mockReturnValueOnce(of(productPage([product], 1)));
    component.goToPage(1);
    expect(sanPhamService.getPage).toHaveBeenLastCalledWith(1, 12, 'Sách');
  });

  it('treats a cleared search as the unfiltered first page', () => {
    component.searchSanPham('Sách');
    component.searchSanPham('  ');
    expect(sanPhamService.getPage).toHaveBeenLastCalledWith(0, 12, '');
    expect(component.isSearched).toBe(false);
  });

  it('recovers the last valid page after deleting its last product', () => {
    vi.stubGlobal('confirm', () => true);
    sanPhamService.getPage
      .mockReturnValueOnce(of(productPage([product], 2, 25)))
      .mockReturnValueOnce(of(productPage([], 2, 24)))
      .mockReturnValueOnce(of(productPage([{ ...product, id: 2 }], 1, 24)));
    component.goToPage(2);
    component.xoaSanPham(product);
    expect(sanPhamService.getPage).toHaveBeenLastCalledWith(1, 12, '');
    expect(component.page).toBe(1);
    expect(component.danhSach[0].id).toBe(2);
    expect(component.actionMessage).toContain('Đã xóa');
  });

  it('does not send duplicate deletes while the first request is pending', () => {
    vi.stubGlobal('confirm', () => true);
    const pending = new Subject<void>();
    sanPhamService.delete.mockReturnValue(pending.asObservable());
    component.xoaSanPham(product);
    component.xoaSanPham(product);
    expect(sanPhamService.delete).toHaveBeenCalledTimes(1);
    pending.next();
  });

  it('recovers page zero when the catalog becomes empty after deletion', () => {
    vi.stubGlobal('confirm', () => true);
    sanPhamService.getPage
      .mockReturnValueOnce(of(productPage([product], 1, 13)))
      .mockReturnValueOnce(of(productPage([], 1, 0)))
      .mockReturnValueOnce(of(productPage([], 0, 0)));
    component.goToPage(1);
    component.xoaSanPham(product);
    expect(sanPhamService.getPage).toHaveBeenLastCalledWith(0, 12, '');
    expect(component.page).toBe(0);
    expect(component.totalPages).toBe(0);
    expect(component.danhSach).toEqual([]);
  });

  it('uses the authenticated personal-page API in my-posts mode', () => {
    component.mode = 'my-posts';
    component.loadSanPham();
    expect(sanPhamService.getMyPostsPage).toHaveBeenCalledWith(0, 12);
    expect(sanPhamService.getMyPosts).not.toHaveBeenCalled();
    expect(fixture.nativeElement.textContent).toContain('Bạn chưa có bài đăng nào.');
  });

  it('ignores a slow response from a previous search', () => {
    const previous = new Subject<SanPhamPage>();
    sanPhamService.getPage.mockReturnValueOnce(previous.asObservable())
      .mockReturnValueOnce(of(productPage([{ ...product, tieuDe: 'New result' }])));
    component.searchSanPham('old');
    component.searchSanPham('new');
    previous.next(productPage([{ ...product, tieuDe: 'Old result' }]));
    expect(previous.observed).toBe(false);
    expect(component.danhSach[0].tieuDe).toBe('New result');
  });

  it('shows request errors without claiming that no results were found', () => {
    sanPhamService.getPage
      .mockReturnValueOnce(throwError(() => ({ message: 'Không tải được trang' })))
      .mockReturnValueOnce(of(productPage([product], 0, 1)));
    component.searchSanPham('Sách');
    fixture.detectChanges();
    expect(component.isLoading).toBe(false);
    expect(component.danhSach).toEqual([]);
    expect(fixture.nativeElement.querySelector('[role="alert"]')?.textContent).toContain('Không tải được trang');
    expect(fixture.nativeElement.textContent).not.toContain('Không tìm thấy sản phẩm phù hợp');
    (fixture.nativeElement.querySelector('[role="alert"] button') as HTMLButtonElement).click();
    expect(sanPhamService.getPage).toHaveBeenLastCalledWith(0, 12, 'Sách');
    expect(component.actionError).toBe('');
    expect(component.danhSach).toEqual([product]);
  });

  it('prevents overlapping page requests and invalid navigation', () => {
    const pending = new Subject<SanPhamPage>();
    sanPhamService.getPage.mockReturnValueOnce(pending.asObservable());
    component.goToPage(1);
    const calls = sanPhamService.getPage.mock.calls.length;
    component.goToPage(2);
    component.goToPage(-1);
    component.goToPage(0.5);
    expect(sanPhamService.getPage).toHaveBeenCalledTimes(calls);
    fixture.destroy();
    expect(pending.observed).toBe(false);
  });
});
