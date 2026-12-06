import { TestBed } from '@angular/core/testing';
import { of } from 'rxjs';
import { vi } from 'vitest';
import { HttpService } from './http-service';
import { SanPhamService } from './san-pham-service';

describe('Product page API', () => {
  it('encodes search text as a query value and keeps personal paging separate', () => {
    const get = vi.fn().mockReturnValue(of({ items: [] }));
    TestBed.configureTestingModule({ providers: [{ provide: HttpService, useValue: { get } }] });
    const service = TestBed.inject(SanPhamService);
    service.getPage(1, 12, ' sách & máy ').subscribe();
    expect(get).toHaveBeenLastCalledWith('san-pham/page?page=1&size=12&keyword=s%C3%A1ch%20%26%20m%C3%A1y');
    service.getPage().subscribe();
    expect(get).toHaveBeenLastCalledWith('san-pham/page?page=0&size=12');
    service.getMyPostsPage(2).subscribe();
    expect(get).toHaveBeenLastCalledWith('san-pham/my-posts/page?page=2&size=12');
  });
});
