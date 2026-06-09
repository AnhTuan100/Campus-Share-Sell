import { ComponentFixture, TestBed } from '@angular/core/testing';
import { ActivatedRoute, convertToParamMap } from '@angular/router';
import { of } from 'rxjs';
import { vi } from 'vitest';
import { AuthService } from '../services/auth-service';
import { TinNhanService } from '../services/tin-nhan-service';
import { Chat } from './chat';

describe('Chat', () => {
  let fixture: ComponentFixture<Chat>;
  let component: Chat;
  let tinNhanService: {
    layTheoPhongChat: ReturnType<typeof vi.fn>;
    guiTinNhanText: ReturnType<typeof vi.fn>;
    guiTinNhanViTri: ReturnType<typeof vi.fn>;
  };

  beforeEach(async () => {
    tinNhanService = {
      layTheoPhongChat: vi.fn().mockReturnValue(of([])),
      guiTinNhanText: vi.fn().mockReturnValue(
        of({
          id: 2,
          phongChatId: 7,
          nguoiGuiId: 4,
          loaiTinNhan: 'TEXT',
          noiDung: 'Xin chao',
        })
      ),
      guiTinNhanViTri: vi.fn().mockReturnValue(of({ id: 3 })),
    };

    await TestBed.configureTestingModule({
      imports: [Chat],
      providers: [
        { provide: TinNhanService, useValue: tinNhanService },
        { provide: AuthService, useValue: { getUserId: () => 4 } },
        {
          provide: ActivatedRoute,
          useValue: { paramMap: of(convertToParamMap({ phongChatId: '7' })) },
        },
      ],
    }).compileComponents();

    fixture = TestBed.createComponent(Chat);
    component = fixture.componentInstance;
    fixture.detectChanges();
  });

  it('does not send empty text messages', () => {
    component.noiDungMoi = '   ';

    component.guiTinNhan();

    expect(tinNhanService.guiTinNhanText).not.toHaveBeenCalled();
  });

  it('sends text without trusting the sender id from the client payload', () => {
    component.noiDungMoi = 'Xin chao';

    component.guiTinNhan();

    expect(tinNhanService.guiTinNhanText).toHaveBeenCalledWith(7, 'Xin chao');
  });

  it('renders Google Maps links for location messages', () => {
    component.danhSachTinNhan = [
      {
        id: 1,
        phongChatId: 7,
        nguoiGuiId: 5,
        loaiTinNhan: 'LOCATION',
        noiDung: 'Vi tri cua toi',
        viDo: 10.5,
        kinhDo: 106.5,
      },
    ];

    fixture.detectChanges();

    const link = fixture.nativeElement.querySelector(
      'a[href="https://www.google.com/maps?q=10.5,106.5"]'
    ) as HTMLAnchorElement;
    expect(link).toBeTruthy();
    expect(link.textContent).toContain('Mo Google Maps');
  });
});
