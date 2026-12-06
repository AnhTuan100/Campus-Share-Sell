import { TestBed } from '@angular/core/testing';
import { provideHttpClient } from '@angular/common/http';
import { HttpTestingController, provideHttpClientTesting } from '@angular/common/http/testing';
import { API_BASE_URL, API_BASE_URL_TOKEN } from './api-config';
import { resolveServerApiBaseUrl } from './server-api-config';
import { environment as production } from '../../environments/environment.production';
import { AuthService } from '../services/auth-service';
import { HttpService } from '../services/http-service';

describe('Deployment API configuration', () => {
  afterEach(() => TestBed.resetTestingModule());
  it('uses a same-origin browser URL in production', () => {
    expect(production.apiBaseUrl).toBe('/api');
  });
  it('provides the selected build environment by default', () => {
    expect(TestBed.inject(API_BASE_URL_TOKEN)).toBe(API_BASE_URL);
  });
  it('uses the injected internal URL for normal and login requests', () => {
    TestBed.configureTestingModule({ providers: [provideHttpClient(), provideHttpClientTesting(),
      { provide: API_BASE_URL_TOKEN, useValue: 'http://backend:8080/api' }] });
    const http = TestBed.inject(HttpTestingController);
    TestBed.inject(HttpService).get('san-pham/page').subscribe();
    http.expectOne('http://backend:8080/api/san-pham/page').flush({});
    TestBed.inject(AuthService).login({ taiKhoan: 'test', matKhau: 'test' }).subscribe({ error: () => {} });
    http.expectOne('http://backend:8080/api/auth/csrf').flush({ token: 'test-csrf' });
    http.expectOne('http://backend:8080/api/auth/login').flush({}, { status: 401, statusText: 'Unauthorized' });
    http.verify();
  });
  it('defaults SSR to a loopback backend without using a request host', () => {
    expect(resolveServerApiBaseUrl(undefined)).toBe('http://127.0.0.1:8080/api');
  });
  it.each(['http://backend:8080/api', 'https://backend.example/api/'])('accepts an explicit internal URL %s', value => {
    expect(resolveServerApiBaseUrl(value)).toBe(value.replace(/\/$/, ''));
  });
  it.each(['', '/api', '//backend/api', 'file:///api', 'https://user:secret@backend/api',
    'https://backend/api?', 'https://backend/api#', 'https://backend/api?token=x', 'https://backend/api#x', 'https://backend/not-api'])('rejects malformed server API configuration %s', value => {
    expect(() => resolveServerApiBaseUrl(value)).toThrow('API_INTERNAL_URL');
  });
});
