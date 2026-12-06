import { TestBed } from '@angular/core/testing';
import { HttpClient, provideHttpClient } from '@angular/common/http';
import { HttpTestingController, provideHttpClientTesting } from '@angular/common/http/testing';
import { Router } from '@angular/router';
import { afterEach, beforeEach, describe, expect, it, vi } from 'vitest';
import { AuthService } from './auth-service';
import { HttpService } from './http-service';
import { API_BASE_URL } from '../config/api-config';

describe('Database-backed session client', () => {
  let auth: AuthService;
  let http: HttpTestingController;
  const navigate = vi.fn().mockResolvedValue(true);
  const metadata = (seconds = 60) => ({ role: 'USER', id: 1, taiKhoan: 'buyer', tenNguoiDung: 'Buyer', expiresAt: Date.now() + seconds * 1000 });
  beforeEach(() => {
    localStorage.clear(); vi.useFakeTimers(); navigate.mockClear();
    TestBed.configureTestingModule({ providers: [provideHttpClient(), provideHttpClientTesting(),
      { provide: Router, useValue: { navigate } }] });
    auth = TestBed.inject(AuthService); http = TestBed.inject(HttpTestingController);
  });
  afterEach(() => { http.verify(); TestBed.resetTestingModule(); vi.useRealTimers(); localStorage.clear(); });
  function login(seconds = 60) {
    auth.login({ taiKhoan: 'buyer', matKhau: 'synthetic' }).subscribe();
    const csrf = http.match(`${API_BASE_URL}/auth/csrf`);
    for (const request of csrf) request.flush({ token: 'csrf-only' });
    const request = http.expectOne(`${API_BASE_URL}/auth/login`);
    expect(request.request.withCredentials).toBe(true);
    expect(request.request.headers.get('X-XSRF-TOKEN')).toBe('csrf-only');
    request.flush(metadata(seconds));
  }
  it('keeps identity in memory and expires without persisting a credential', () => {
    login(10); expect(auth.isLoggedIn()).toBe(true); expect(localStorage.length).toBe(0);
    vi.advanceTimersByTime(10000);
    expect(auth.isLoggedIn()).toBe(false); expect(navigate).toHaveBeenCalled();
  });
  it('restores login through credentialed no-transfer-cache API metadata', async () => {
    const restoring = auth.restoreSession();
    const request = http.expectOne(`${API_BASE_URL}/auth/session`);
    expect(request.request.withCredentials).toBe(true);
    expect(request.request.transferCache).toBe(false);
    request.flush(metadata()); await restoring;
    expect(auth.getUserId()).toBe(1); expect(localStorage.length).toBe(0);
  });
  it('does not pretend logout succeeded if the server cannot revoke it', () => {
    login(); auth.logout().subscribe({ error: () => {} });
    http.expectOne(`${API_BASE_URL}/auth/logout`).flush({}, { status: 503, statusText: 'Unavailable' });
    expect(auth.isLoggedIn()).toBe(true);
  });
  it('clears identity only after successful server logout', () => {
    login(); auth.logout().subscribe();
    http.expectOne(`${API_BASE_URL}/auth/logout`).flush(null, { status: 204, statusText: 'No Content' });
    expect(auth.isLoggedIn()).toBe(false);
  });
  it('sends no bearer token and expires a matching 401', () => {
    login(); TestBed.inject(HttpService).get('private').subscribe({ error: () => {} });
    const request = http.expectOne(`${API_BASE_URL}/private`);
    expect(request.request.headers.has('Authorization')).toBe(false);
    request.flush({}, { status: 401, statusText: 'Unauthorized' }); expect(auth.isLoggedIn()).toBe(false);
  });
  it('ignores stale 401 responses after a newer login', () => {
    login(); TestBed.inject(HttpService).get('private').subscribe({ error: () => {} });
    const stale = http.expectOne(`${API_BASE_URL}/private`); login(120);
    stale.flush({}, { status: 401, statusText: 'Unauthorized' }); expect(auth.isLoggedIn()).toBe(true);
  });
  it('preserves the session on an authorization 403', () => {
    login(); TestBed.inject(HttpService).get('private').subscribe({ error: () => {} });
    http.expectOne(`${API_BASE_URL}/private`).flush({}, { status: 403, statusText: 'Forbidden' });
    expect(auth.isLoggedIn()).toBe(true);
  });
  it('cancels the old expiry timer when login is refreshed', () => {
    login(10); vi.advanceTimersByTime(5000); login(60); vi.advanceTimersByTime(5000);
    expect(auth.isLoggedIn()).toBe(true); expect(navigate).not.toHaveBeenCalled();
  });
  it('never restores private identity or reads browser storage during SSR', async () => {
    localStorage.setItem('token', 'legacy');
    const server = new AuthService(TestBed.inject(HttpClient), 'server', null);
    await server.restoreSession();
    expect(server.isLoggedIn()).toBe(false); expect(localStorage.getItem('token')).toBe('legacy');
    server.ngOnDestroy();
  });
  it('removes legacy credentials rather than trusting a stored administrator role', () => {
    localStorage.setItem('token', 'legacy'); localStorage.setItem('role', 'ADMIN');
    const fresh = new AuthService(TestBed.inject(HttpClient), 'browser', TestBed.inject(Router));
    expect(fresh.isAdmin()).toBe(false); expect(localStorage.length).toBe(0); fresh.ngOnDestroy();
  });
  it('does not overwrite a newer login with an older restore response', async () => {
    const pending = auth.restoreSession();
    const old = http.expectOne(`${API_BASE_URL}/auth/session`);
    login(); old.flush({ ...metadata(), id: 99 }); await pending;
    expect(auth.getUserId()).toBe(1);
  });
  it('refreshes CSRF and retries exactly once only for explicit CSRF rejection', () => {
    login(); auth.logout().subscribe({ error: () => {} });
    http.expectOne(`${API_BASE_URL}/auth/logout`).flush({ code: 'CSRF_INVALID' }, { status: 403, statusText: 'Forbidden' });
    http.expectOne(`${API_BASE_URL}/auth/csrf`).flush({ token: 'new-csrf' });
    const retried = http.expectOne(`${API_BASE_URL}/auth/logout`);
    expect(retried.request.headers.get('X-XSRF-TOKEN')).toBe('new-csrf');
    retried.flush({ code: 'CSRF_INVALID' }, { status: 403, statusText: 'Forbidden' });
    expect(auth.isLoggedIn()).toBe(true);
  });
});
