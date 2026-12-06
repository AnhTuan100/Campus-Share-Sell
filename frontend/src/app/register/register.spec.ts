import { ComponentFixture, TestBed } from '@angular/core/testing';
import { provideRouter } from '@angular/router';
import { Router } from '@angular/router';
import { of, Subject } from 'rxjs';
import { vi } from 'vitest';
import { AuthService } from '../services/auth-service';

import { Register } from './register';

describe('Register', () => {
  let component: Register;
  let fixture: ComponentFixture<Register>;
  let router: Router;
  let registerSpy: ReturnType<typeof vi.fn>;

  beforeEach(async () => {
    registerSpy = vi.fn().mockReturnValue(of({}));

    await TestBed.configureTestingModule({
      imports: [Register],
      providers: [
        provideRouter([]),
        {
          provide: AuthService,
          useValue: {
            register: registerSpy,
          },
        },
      ],
    }).compileComponents();

    fixture = TestBed.createComponent(Register);
    component = fixture.componentInstance;
    router = TestBed.inject(Router);
    await fixture.whenStable();
  });

  it('should create', () => {
    expect(component).toBeTruthy();
  });

  it('renders a delayed throttling error and leaves the form ready for retry', async () => {
    const response = new Subject<never>();
    registerSpy.mockReturnValue(response);
    component.register();
    fixture.changeDetectorRef.markForCheck();
    fixture.detectChanges();
    response.error({ status: 429, error: { message: 'Quá nhiều yêu cầu. Vui lòng thử lại sau.' } });
    await fixture.whenStable();
    expect(fixture.nativeElement.querySelector('[role="alert"]')?.textContent)
      .toContain('Quá nhiều yêu cầu. Vui lòng thử lại sau.');
    expect(component.isLoading).toBe(false);
  });

  it('navigates to login after successful registration', () => {
    const navigateSpy = vi.spyOn(router, 'navigate').mockResolvedValue(true);

    component.registerForm = {
      taiKhoan: 'sv01',
      matKhau: '123456',
      tenNguoiDung: 'Sinh vien Demo',
      sdt: '0900000001',
      email: 'sv01@example.com',
    };

    component.register();

    expect(registerSpy).toHaveBeenCalledWith(component.registerForm);
    expect(navigateSpy).toHaveBeenCalledWith(['/login']);
  });
});
