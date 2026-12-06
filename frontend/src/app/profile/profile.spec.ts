import { ComponentFixture, TestBed } from '@angular/core/testing';
import { provideRouter } from '@angular/router';
import { NEVER, Observable, of, Subject } from 'rxjs';
import { AuthService } from '../services/auth-service';
import { GiaoDichService } from '../services/giao-dich-service';
import { HttpService } from '../services/http-service';
import { SanPhamService } from '../services/san-pham-service';

import { Profile } from './profile';

describe('Profile', () => {
  let component: Profile;
  let fixture: ComponentFixture<Profile>;
  let profileSubject: Subject<any>;
  let updateProfileSubject: Subject<any>;
  let profileRequest$: Observable<any>;
  let updateProfileRequest$: Observable<any>;
  let lastUpdatePath = '';
  let lastUpdatePayload: any;

  beforeEach(async () => {
    profileSubject = new Subject<any>();
    updateProfileSubject = new Subject<any>();
    profileRequest$ = profileSubject.asObservable();
    updateProfileRequest$ = updateProfileSubject.asObservable();
    lastUpdatePath = '';
    lastUpdatePayload = undefined;

    await TestBed.configureTestingModule({
      imports: [Profile],
      providers: [
        provideRouter([
          { path: 'login', component: Profile },
        ]),
        {
          provide: AuthService,
          useValue: {
            isLoggedIn: () => true,
            isAdmin: () => false,
            getUserId: () => 1,
            updateDisplayName: () => undefined,
          },
        },
        {
          provide: HttpService,
          useValue: {
            get: (path: string) => path === 'user/profile' ? profileRequest$ : of([]),
            put: (path: string, payload: any) => {
              lastUpdatePath = path;
              lastUpdatePayload = payload;
              return updateProfileRequest$;
            },
          },
        },
        {
          provide: GiaoDichService,
          useValue: {
            getCuaToi: () => of([]),
            getBanRa: () => of([]),
            ketThuc: () => of({}),
          },
        },
        {
          provide: SanPhamService,
          useValue: {
            getMyPosts: () => of([]),
            getPage: () => of({ items: [], page: 0, size: 12, totalItems: 0, totalPages: 0 }),
            getMyPostsPage: () => of({ items: [], page: 0, size: 12, totalItems: 0, totalPages: 0 }),
            getAllSanPham: () => of([]),
            search: () => of([]),
            delete: () => of(undefined),
          },
        },
      ],
    }).compileComponents();

    fixture = TestBed.createComponent(Profile);
    component = fixture.componentInstance;
    fixture.detectChanges();
    await fixture.whenStable();
  });

  it('should create', () => {
    expect(component).toBeTruthy();
  });

  it('updates the view when profile data finishes loading asynchronously', () => {
    profileSubject.next({
      id: 1,
      taiKhoan: 'sv01',
      tenNguoiDung: 'Sinh vien',
      sdt: '0900000000',
      email: 'sv@example.com',
      role: 'USER',
    });

    const compiled = fixture.nativeElement as HTMLElement;
    expect(compiled.querySelector('.profile-wrapper')).not.toBeNull();
    expect(compiled.textContent).toContain('Sinh vien');
  });

  it('does not expose a renter finish action from the purchase tab', () => {
    expect('coTheKetThucBenMua' in component).toBe(false);
  });

  it('allows the owner to finish a rental from the sales tab', () => {
    const giaoDich = {
      trangThai: 'DANG_THUE',
      sanPham: { loai: 'RENT' },
    } as any;

    expect(component.coTheKetThucBenBan(giaoDich)).toBe(true);
  });

  it('stops showing the profile loading state when the profile request times out', async () => {
    vi.useFakeTimers();
    profileRequest$ = NEVER;
    component.loadProfile();

    vi.advanceTimersByTime(8000);
    await Promise.resolve();

    const compiled = fixture.nativeElement as HTMLElement;
    expect(compiled.textContent).not.toContain('Đang tải thông tin cá nhân');
    expect(component.profileLoading).toBe(false);
    expect(component.error).toBeTruthy();
    vi.useRealTimers();
  });

  it('updates contact details in the view as soon as profile save succeeds', () => {
    profileSubject.next({
      id: 1,
      taiKhoan: 'sv01',
      tenNguoiDung: 'Sinh vien cu',
      sdt: '0900000000',
      email: 'old@example.com',
      role: 'USER',
    });

    component.startEdit();
    component.editForm = {
      tenNguoiDung: 'Sinh vien moi',
      sdt: '0911111111',
      email: 'new@example.com',
    };

    component.saveProfile();
    updateProfileSubject.next({
      id: 1,
      taiKhoan: 'sv01',
      tenNguoiDung: 'Sinh vien moi',
      sdt: '0911111111',
      email: 'new@example.com',
      role: 'USER',
    });

    const compiled = fixture.nativeElement as HTMLElement;
    expect(lastUpdatePath).toBe('user/profile');
    expect(lastUpdatePayload).toEqual({
      tenNguoiDung: 'Sinh vien moi',
      sdt: '0911111111',
      email: 'new@example.com',
    });
    expect(compiled.textContent).toContain('Sinh vien moi');
    expect(compiled.textContent).toContain('0911111111');
    expect(compiled.textContent).toContain('new@example.com');
    expect(compiled.textContent).not.toContain('Sinh vien cu');
  });
});
