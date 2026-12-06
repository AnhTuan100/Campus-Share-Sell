import { TestBed } from '@angular/core/testing';
import { of } from 'rxjs';
import { vi } from 'vitest';
import { HttpService } from './http-service';
import { TinNhanService } from './tin-nhan-service';

describe('TinNhanService', () => {
  let httpService: {
    get: ReturnType<typeof vi.fn>;
    post: ReturnType<typeof vi.fn>;
  };
  let service: TinNhanService;

  beforeEach(() => {
    httpService = {
      get: vi.fn().mockReturnValue(of([])),
      post: vi.fn().mockReturnValue(of({ id: 1 })),
    };

    TestBed.configureTestingModule({
      providers: [
        TinNhanService,
        { provide: HttpService, useValue: httpService },
      ],
    });

    service = TestBed.inject(TinNhanService);
  });

  it('fetches messages by room id', () => {
    service.layTheoPhongChat(7).subscribe();

    expect(httpService.get).toHaveBeenCalledWith('tin-nhan/phong-chat/7');
  });
  it('uses the bounded cursor endpoint for latest and incremental pages', () => {
    service.layTrang(7).subscribe();
    expect(httpService.get).toHaveBeenLastCalledWith('tin-nhan/phong-chat/7/page?size=50');
    service.layTrang(7, { afterId: 0, size: 25 }).subscribe();
    expect(httpService.get).toHaveBeenLastCalledWith('tin-nhan/phong-chat/7/page?size=25&afterId=0');
    service.layTrang(7, { beforeId: 99 }).subscribe();
    expect(httpService.get).toHaveBeenLastCalledWith('tin-nhan/phong-chat/7/page?size=50&beforeId=99');
  });

  it('sends a text message payload', () => {
    service.guiTinNhanText(7, 'Xin chào').subscribe();

    expect(httpService.post).toHaveBeenCalledWith('tin-nhan', {
      phongChatId: 7,
      loaiTinNhan: 'TEXT',
      noiDung: 'Xin chào',
    });
  });

  it('sends a location message payload with resolved address text', () => {
    service.guiTinNhanViTri(7, 10.5, 106.5, 'Ký túc xá khu A').subscribe();

    expect(httpService.post).toHaveBeenCalledWith('tin-nhan', {
      phongChatId: 7,
      loaiTinNhan: 'LOCATION',
      noiDung: 'Ký túc xá khu A',
      viDo: 10.5,
      kinhDo: 106.5,
    });
  });
});
