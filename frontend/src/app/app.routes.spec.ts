import { HttpClient, provideHttpClient } from '@angular/common/http';
import { API_BASE_URL } from './config/api-config';
import { HttpTestingController, provideHttpClientTesting } from '@angular/common/http/testing';
import { TestBed } from '@angular/core/testing';
import { provideRouter } from '@angular/router';
import { RouterTestingHarness } from '@angular/router/testing';
import { AuthService } from './services/auth-service';
import { routes } from './app.routes';

describe('Lazy route deep links', () => {
  beforeEach(() => {
    TestBed.configureTestingModule({
      providers: [
        provideRouter(routes),
        provideHttpClient(),
        provideHttpClientTesting(),
        { provide: AuthService, useValue: {
          isLoggedIn: () => true, isAdmin: () => true, getRole: () => 'ADMIN',
          getUserId: () => 44, getTenNguoiDung: () => 'Test user',
          currentRevision: () => 0,
          request: (method: string, path: string, body: unknown) => TestBed.inject(HttpClient).request(method, `${API_BASE_URL}/${path}`, { body }),
        } },
      ],
    });
  });

  it.each([
    ['/login', 'Đăng Nhập'],
    ['/register', 'Đăng Ký Tài Khoản'],
    ['/san-pham/12', 'Đang tải thông tin sản phẩm'],
    ['/chat/7', 'Trao đổi về sản phẩm'],
    ['/profile', 'Trang Cá Nhân'],
    ['/admin', 'Quản trị hệ thống'],
  ])('opens %s directly without loading the home screen first', async (url, text) => {
    const harness = await RouterTestingHarness.create(url);
    expect(harness.routeNativeElement?.textContent).toContain(text);
    const http = TestBed.inject(HttpTestingController);
    for (const request of http.match(() => true)) {
      if (!request.cancelled) {
        request.flush(null, { status: 503, statusText: 'Synthetic test response' });
      }
    }
    harness.fixture.destroy();
  });
});
