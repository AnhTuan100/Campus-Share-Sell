import { TestBed } from '@angular/core/testing';
import { of } from 'rxjs';
import { vi } from 'vitest';
import { HttpService } from './http-service';
import { PhongChatService } from './phong-chat-service';

describe('PhongChatService', () => {
  it('creates or fetches a room with product and buyer ids', () => {
    const httpService = {
      get: vi.fn().mockReturnValue(of([])),
      post: vi.fn().mockReturnValue(of({ id: 9 })),
    };

    TestBed.configureTestingModule({
      providers: [
        PhongChatService,
        { provide: HttpService, useValue: httpService },
      ],
    });

    TestBed.inject(PhongChatService)
      .taoHoacLayPhongChat({
        sanPhamId: 12,
        nguoiMuaId: 34,
      })
      .subscribe();

    expect(httpService.post).toHaveBeenCalledWith('phong-chat', {
      sanPhamId: 12,
      nguoiMuaId: 34,
    });
  });

  it('fetches buyer chat rooms by product id', () => {
    const httpService = {
      get: vi.fn().mockReturnValue(of([])),
      post: vi.fn().mockReturnValue(of({ id: 9 })),
    };

    TestBed.configureTestingModule({
      providers: [
        PhongChatService,
        { provide: HttpService, useValue: httpService },
      ],
    });

    TestBed.inject(PhongChatService).layTheoSanPham(12).subscribe();

    expect(httpService.get).toHaveBeenCalledWith('phong-chat/san-pham/12');
  });
});
