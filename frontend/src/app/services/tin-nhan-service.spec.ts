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

  it('sends a text message payload', () => {
    service.guiTinNhanText(7, 4, 'Xin chao').subscribe();

    expect(httpService.post).toHaveBeenCalledWith('tin-nhan', {
      phongChatId: 7,
      nguoiGuiId: 4,
      loaiTinNhan: 'TEXT',
      noiDung: 'Xin chao',
    });
  });

  it('sends a location message payload', () => {
    service.guiTinNhanViTri(7, 4, 10.5, 106.5).subscribe();

    expect(httpService.post).toHaveBeenCalledWith('tin-nhan', {
      phongChatId: 7,
      nguoiGuiId: 4,
      loaiTinNhan: 'LOCATION',
      noiDung: 'Vi tri cua toi',
      viDo: 10.5,
      kinhDo: 106.5,
    });
  });
});
