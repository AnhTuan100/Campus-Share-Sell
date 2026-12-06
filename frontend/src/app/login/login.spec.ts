import { ComponentFixture, TestBed } from '@angular/core/testing';
import { provideRouter } from '@angular/router';
import { AuthService } from '../services/auth-service';
import { Subject } from 'rxjs';

import { Login } from './login';

describe('Login', () => {
  let component: Login;
  let fixture: ComponentFixture<Login>;

  beforeEach(async () => {
    await TestBed.configureTestingModule({
      imports: [Login],
      providers: [
        provideRouter([]),
        {
          provide: AuthService,
          useValue: {
            login: () => undefined,
          },
        },
      ],
    }).compileComponents();

    fixture = TestBed.createComponent(Login);
    component = fixture.componentInstance;
    await fixture.whenStable();
  });

  it('should create', () => {
    expect(component).toBeTruthy();
  });

  it('renders an asynchronous login rejection and enables retry without another user event', async () => {
    const response = new Subject<never>();
    vi.spyOn(TestBed.inject(AuthService), 'login').mockReturnValue(response);
    component.login();
    fixture.changeDetectorRef.markForCheck();
    fixture.detectChanges();
    response.error({ error: { message: 'Thông tin đăng nhập không chính xác' } });
    await fixture.whenStable();

    expect(fixture.nativeElement.querySelector('[role="alert"]')?.textContent)
      .toContain('Thông tin đăng nhập không chính xác');
    expect(component.isLoading).toBe(false);
  });

  it('connects the account label and inline error to the invalid field', async () => {
    const input = fixture.nativeElement.querySelector('input[name="taiKhoan"]') as HTMLInputElement;
    expect(input.labels?.[0]?.textContent).toContain('Tài khoản');
    input.dispatchEvent(new Event('blur'));
    fixture.detectChanges();
    await fixture.whenStable();
    fixture.detectChanges();

    expect(input.getAttribute('aria-invalid')).toBe('true');
    const description = input.getAttribute('aria-describedby');
    expect(description).toBeTruthy();
    expect(fixture.nativeElement.querySelector(`#${description}`)?.textContent)
      .toContain('Tài khoản không được để trống');
  });
});
