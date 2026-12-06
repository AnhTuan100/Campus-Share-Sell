import { ComponentFixture, TestBed } from '@angular/core/testing';
import { ActivatedRoute, convertToParamMap } from '@angular/router';
import { BehaviorSubject, NEVER, of, Subject, throwError, map, Observable } from 'rxjs';
import { vi } from 'vitest';
import { AuthService } from '../services/auth-service';
import { LocationLookupService } from '../services/location-lookup-service';
import { TinNhanService } from '../services/tin-nhan-service';
import { Chat } from './chat';

describe('Chat', () => {
  let fixture: ComponentFixture<Chat>;
  let component: Chat;
  let routeParams: BehaviorSubject<ReturnType<typeof convertToParamMap>>;
  let tinNhanService: {
    layTheoPhongChat: ReturnType<typeof vi.fn>;
    layTrang: ReturnType<typeof vi.fn>;
    guiTinNhanText: ReturnType<typeof vi.fn>;
    guiTinNhanViTri: ReturnType<typeof vi.fn>;
  };
  let locationLookupService: {
    layDiaChiGanDung: ReturnType<typeof vi.fn>;
  };

  beforeEach(async () => {
    routeParams = new BehaviorSubject(convertToParamMap({ phongChatId: '7' }));
    vi.spyOn(document, 'visibilityState', 'get').mockReturnValue('visible');
    const legacyRead = vi.fn<(id: number) => Observable<{ id: number }[]>>().mockReturnValue(of([]));
    tinNhanService = {
      layTrang: vi.fn((id: number) => legacyRead(id).pipe(map((items: { id: number }[]) => ({
        items, hasMore: false, oldestId: items[0]?.id ?? null, newestId: items[items.length - 1]?.id ?? null,
      })))),
      layTheoPhongChat: legacyRead,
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
    locationLookupService = {
      layDiaChiGanDung: vi.fn().mockReturnValue(of('Ký túc xá khu A')),
    };

    await TestBed.configureTestingModule({
      imports: [Chat],
      providers: [
        { provide: TinNhanService, useValue: tinNhanService },
        { provide: LocationLookupService, useValue: locationLookupService },
        { provide: AuthService, useValue: { getUserId: () => 4 } },
        {
          provide: ActivatedRoute,
          useValue: { paramMap: routeParams.asObservable() },
        },
      ],
    }).compileComponents();

    Object.defineProperty(window, 'isSecureContext', {
      configurable: true,
      value: true,
    });
    Object.defineProperty(window, 'location', {
      configurable: true,
      value: { hostname: 'localhost' },
    });

    fixture = TestBed.createComponent(Chat);
    component = fixture.componentInstance;
    fixture.detectChanges();
  });

  afterEach(() => {
    fixture.destroy();
    routeParams.complete();
    vi.restoreAllMocks();
    vi.unstubAllGlobals();
    vi.useRealTimers();
  });

  it('does not send empty text messages', () => {
    component.noiDungMoi.set('   ');

    component.guiTinNhan();

    expect(tinNhanService.guiTinNhanText).not.toHaveBeenCalled();
  });

  it('polls after the confirmed read cursor and never skips peers because of a send acknowledgement', () => {
    const message = (id: number) => ({ id, phongChatId: 7, nguoiGuiId: 4, loaiTinNhan: 'TEXT', noiDung: `Message ${id}` });
    tinNhanService.layTrang.mockReturnValueOnce(of({ items: [message(10)], hasMore: false, oldestId: 10, newestId: 10 }));
    component.taiTinNhan();
    tinNhanService.guiTinNhanText.mockReturnValue(of(message(13)));
    tinNhanService.layTrang.mockReturnValueOnce(of({ items: [message(11), message(12), message(13)], hasMore: false, oldestId: 11, newestId: 13 }));
    component.noiDungMoi.set('Message 13'); component.guiTinNhan();
    expect(tinNhanService.layTrang).toHaveBeenLastCalledWith(7, { afterId: 10, size: 50 });
    expect(component.danhSachTinNhan().map(message => message.id)).toEqual([10, 11, 12, 13]);
  });

  it('uses a bounded rendering window while preserving stable message identity', () => {
    const messages = Array.from({ length: 600 }, (_, index) => ({ id: index + 1, phongChatId: 7, nguoiGuiId: 5, loaiTinNhan: 'TEXT', noiDung: 'Synthetic' }));
    tinNhanService.layTrang.mockReturnValueOnce(of({ items: messages, hasMore: true, oldestId: 1, newestId: 600 }));
    component.taiTinNhan();
    expect(component.danhSachTinNhan()).toHaveLength(500);
    expect(component.danhSachTinNhan()[0].id).toBe(101);
  });

  it('keeps the draft on a send failure without overwriting a newer draft', () => {
    const pending = new Subject<never>(); tinNhanService.guiTinNhanText.mockReturnValue(pending);
    component.noiDungMoi.set('Original'); component.guiTinNhan();
    pending.error({ message: 'Offline' }); expect(component.noiDungMoi()).toBe('Original');
    const second = new Subject<never>(); tinNhanService.guiTinNhanText.mockReturnValue(second);
    component.guiTinNhan(); component.noiDungMoi.set('New draft'); second.error({ message: 'Offline' });
    expect(component.noiDungMoi()).toBe('New draft');
  });

  it('loads older IDs without polling or sending until returning to latest and keeps the draft', () => {
    const message = (id: number) => ({ id, phongChatId: 7, nguoiGuiId: 5, loaiTinNhan: 'TEXT', noiDung: `Message ${id}` });
    tinNhanService.layTrang.mockReturnValueOnce(of({ items: [message(50), message(51)], hasMore: true, oldestId: 50, newestId: 51 }));
    component.taiTinNhan(); component.noiDungMoi.set('Draft stays');
    tinNhanService.layTrang.mockReturnValueOnce(of({ items: [message(48), message(49)], hasMore: true, oldestId: 48, newestId: 49 }));
    component.taiTinCu();
    expect(tinNhanService.layTrang).toHaveBeenLastCalledWith(7, { size: 50, beforeId: 50 });
    expect(component.danhSachTinNhan().map(item => item.id)).toEqual([48, 49, 50, 51]);
    tinNhanService.layTrang.mockClear(); component.taiTinNhan(true); component.guiTinNhan();
    expect(tinNhanService.layTrang).not.toHaveBeenCalled(); expect(tinNhanService.guiTinNhanText).not.toHaveBeenCalled();
    tinNhanService.layTrang.mockReturnValueOnce(of({ items: [message(52)], hasMore: true, oldestId: 52, newestId: 52 }));
    component.veTinMoiNhat(); expect(component.historyMode()).toBe(false); expect(component.noiDungMoi()).toBe('Draft stays');
    expect(component.danhSachTinNhan().map(item => item.id)).toEqual([52]);
  });

  it('keeps the acknowledged message if the subsequent poll fails and removes its optimistic duplicate', () => {
    tinNhanService.layTrang.mockReturnValueOnce(throwError(() => ({ message: 'Read unavailable' })));
    component.noiDungMoi.set('Xin chao'); component.guiTinNhan();
    expect(component.danhSachTinNhan()).toHaveLength(1);
    expect(component.danhSachTinNhan()[0].id).toBe(2);
  });

  it('cancels pending text responses when the route changes', () => {
    const pending = new Subject<unknown>(); tinNhanService.guiTinNhanText.mockReturnValue(pending);
    component.noiDungMoi.set('Room seven'); component.guiTinNhan();
    routeParams.next(convertToParamMap({ phongChatId: '8' }));
    pending.next({ id: 200, phongChatId: 7, nguoiGuiId: 4, loaiTinNhan: 'TEXT', noiDung: 'Wrong room' });
    expect(pending.observed).toBe(false); expect(component.isSendingText()).toBe(false);
    expect(component.danhSachTinNhan()).toEqual([]); expect(component.noiDungMoi()).toBe('');
  });

  it('ignores a late geolocation permission result after changing rooms', () => {
    let complete!: PositionCallback;
    vi.stubGlobal('navigator', { userAgent: navigator.userAgent, geolocation: {
      getCurrentPosition: (success: PositionCallback) => { complete = success; },
    } });
    component.guiViTri(); routeParams.next(convertToParamMap({ phongChatId: '8' }));
    complete({ coords: { latitude: 10, longitude: 106 } } as GeolocationPosition);
    expect(locationLookupService.layDiaChiGanDung).not.toHaveBeenCalled();
    expect(tinNhanService.guiTinNhanViTri).not.toHaveBeenCalled(); expect(component.isSendingLocation()).toBe(false);
  });

  it('bounds forward catch-up work per polling cycle and keeps overlapping IDs unique', async () => {
    tinNhanService.layTrang.mockClear().mockImplementation((_room, cursor) => {
      const id = (cursor.afterId ?? 0) + 1;
      return of({ items: [{ id, phongChatId: 7, nguoiGuiId: 5, loaiTinNhan: 'TEXT', noiDung: 'Synthetic' }], hasMore: true, oldestId: id, newestId: id });
    });
    component.taiTinNhan(true); await Promise.resolve(); await Promise.resolve();
    expect(tinNhanService.layTrang).toHaveBeenCalledTimes(3);
    expect(component.danhSachTinNhan().map(item => item.id)).toEqual([1, 2, 3]);
  });

  it('keeps only one polling read in flight on a slow connection', () => {
    component.ngOnDestroy();
    vi.useFakeTimers();
    const pending = new Subject<[]>();
    tinNhanService.layTheoPhongChat.mockClear().mockReturnValue(pending.asObservable());
    component.ngOnInit();
    vi.advanceTimersByTime(15000);

    console.log('Message requests over 15 seconds with a pending response:', tinNhanService.layTheoPhongChat.mock.calls.length);
    expect(tinNhanService.layTheoPhongChat).toHaveBeenCalledTimes(1);
  });

  it('pauses automatic message reads while the tab is hidden', () => {
    component.ngOnDestroy();
    vi.useFakeTimers();
    component.ngOnInit();
    tinNhanService.layTheoPhongChat.mockClear();
    vi.spyOn(document, 'visibilityState', 'get').mockReturnValue('hidden');
    vi.advanceTimersByTime(60000);

    console.log('Automatic message requests during one hidden minute:', tinNhanService.layTheoPhongChat.mock.calls.length);
    expect(tinNhanService.layTheoPhongChat).not.toHaveBeenCalled();

    vi.spyOn(document, 'visibilityState', 'get').mockReturnValue('visible');
    vi.advanceTimersByTime(5000);
    expect(tinNhanService.layTheoPhongChat).toHaveBeenCalledTimes(1);
  });

  it('a send-triggered refresh supersedes an older pending message read', () => {
    const pending = new Subject<unknown[]>();
    const fresh = [{ id: 3, phongChatId: 7, nguoiGuiId: 5, loaiTinNhan: 'TEXT', noiDung: 'New' }];
    tinNhanService.layTheoPhongChat.mockReturnValueOnce(pending.asObservable()).mockReturnValueOnce(of(fresh));
    component.taiTinNhan();
    component.taiTinNhan(true, true);
    pending.next([{ id: 1, phongChatId: 7, nguoiGuiId: 5, loaiTinNhan: 'TEXT', noiDung: 'Old' }]);
    expect(component.danhSachTinNhan()).toEqual(fresh);
  });

  it('a failed read releases the polling slot so it can retry', () => {
    tinNhanService.layTheoPhongChat.mockReturnValueOnce(throwError(() => ({ message: 'Network error' })))
      .mockReturnValueOnce(of([]));
    tinNhanService.layTheoPhongChat.mockClear();
    component.taiTinNhan(true);
    component.taiTinNhan(true);
    expect(tinNhanService.layTheoPhongChat).toHaveBeenCalledTimes(2);
    expect(component.errorMessage()).toBe('');
  });

  it('losing room access cancels pending sends so a late acknowledgement cannot repopulate private content', () => {
    const pending = new Subject<unknown>(); tinNhanService.guiTinNhanText.mockReturnValue(pending);
    component.noiDungMoi.set('Private pending text'); component.guiTinNhan();
    tinNhanService.layTrang.mockReturnValueOnce(throwError(() => ({ status: 403, message: 'Forbidden' })));
    component.taiTinNhan(true, true);
    expect(pending.observed).toBe(false);
    pending.next({ id: 10, phongChatId: 7, nguoiGuiId: 4, loaiTinNhan: 'TEXT', noiDung: 'Private pending text' });
    expect(component.danhSachTinNhan()).toEqual([]); expect(component.ready()).toBe(false);
  });

  it('switching rooms cancels the read for the old conversation', () => {
    const pending = new Subject<unknown[]>();
    const fresh = [{ id: 4, phongChatId: 8, nguoiGuiId: 6, loaiTinNhan: 'TEXT', noiDung: 'Room 8' }];
    tinNhanService.layTheoPhongChat.mockReturnValueOnce(pending.asObservable()).mockReturnValueOnce(of(fresh));
    component.taiTinNhan();
    routeParams.next(convertToParamMap({ phongChatId: '8' }));
    pending.next([{ id: 1, phongChatId: 7, nguoiGuiId: 5, loaiTinNhan: 'TEXT', noiDung: 'Room 7' }]);
    expect(component.phongChatId).toBe(8);
    expect(component.danhSachTinNhan()).toEqual(fresh);
  });

  it('unsubscribes pending message reads and route changes on destruction', () => {
    const pending = new Subject<[]>();
    tinNhanService.layTheoPhongChat.mockReturnValue(pending.asObservable());
    component.taiTinNhan();
    component.ngOnDestroy();
    tinNhanService.layTheoPhongChat.mockClear();
    routeParams.next(convertToParamMap({ phongChatId: '8' }));
    expect(pending.observed).toBe(false);
    expect(tinNhanService.layTheoPhongChat).not.toHaveBeenCalled();
  });

  it('retains message DOM nodes when polling returns new objects for the same IDs', () => {
    const messages = Array.from({ length: 50 }, (_, index) => ({
      id: index + 1, phongChatId: 7, nguoiGuiId: 5,
      loaiTinNhan: 'TEXT', noiDung: `Message ${index}`,
    }));
    tinNhanService.layTheoPhongChat.mockReturnValueOnce(of(messages));
    component.taiTinNhan();
    const before = [...fixture.nativeElement.querySelectorAll('.message-row')];
    tinNhanService.layTheoPhongChat.mockReturnValueOnce(of(messages.map(message => ({ ...message }))));
    component.taiTinNhan(true);
    const after = [...fixture.nativeElement.querySelectorAll('.message-row')];
    const retained = after.filter((node, index) => node === before[index]).length;
    console.log('Message rows retained after a 50-message poll:', retained);
    expect(retained).toBe(50);
  });

  it('rejects oversized text without clearing the draft or sending a request', () => {
    const draft = 'a'.repeat(5001);
    component.noiDungMoi.set(draft);
    component.guiTinNhan();
    fixture.detectChanges();

    expect(tinNhanService.guiTinNhanText).not.toHaveBeenCalled();
    expect(component.noiDungMoi()).toBe(draft);
    expect(fixture.nativeElement.querySelector('[role="alert"]')?.textContent).toContain('5.000');
  });

  it('allows a text message exactly at the backend limit', () => {
    const draft = 'a'.repeat(5000);
    component.noiDungMoi.set(draft);
    component.guiTinNhan();
    expect(tinNhanService.guiTinNhanText).toHaveBeenCalledWith(7, draft);
  });

  it('sends text without trusting the sender id from the client payload', () => {
    component.noiDungMoi.set('Xin chao');

    component.guiTinNhan();

    expect(tinNhanService.guiTinNhanText).toHaveBeenCalledWith(7, 'Xin chao');
  });

  it('shows a text message immediately while the send request is pending', () => {
    const pendingResponse = new Subject<any>();
    tinNhanService.guiTinNhanText.mockReturnValue(pendingResponse.asObservable());
    component.noiDungMoi.set('Tin nhan nhanh');

    component.guiTinNhan();

    expect(component.danhSachTinNhan()).toContainEqual(
      expect.objectContaining({
        phongChatId: 7,
        nguoiGuiId: 4,
        loaiTinNhan: 'TEXT',
        noiDung: 'Tin nhan nhanh',
      })
    );
    expect(component.noiDungMoi()).toBe('');
  });

  it('updates the chat DOM immediately after sending a text message', () => {
    const pendingResponse = new Subject<any>();
    tinNhanService.guiTinNhanText.mockReturnValue(pendingResponse.asObservable());
    component.noiDungMoi.set('Tin hien ngay');

    component.guiTinNhan();

    expect(fixture.nativeElement.textContent).toContain('Tin hien ngay');
  });

  it('reloads messages from the server after sending text successfully', () => {
    tinNhanService.layTheoPhongChat.mockClear();
    tinNhanService.layTheoPhongChat
      .mockReturnValue(
        of([
          {
            id: 9,
            phongChatId: 7,
            nguoiGuiId: 4,
            loaiTinNhan: 'TEXT',
            noiDung: 'Tin server',
          },
        ])
      );
    tinNhanService.guiTinNhanText.mockReturnValue(
      of({
        id: 9,
        phongChatId: 7,
        nguoiGuiId: 4,
        loaiTinNhan: 'TEXT',
        noiDung: 'Tin server',
      })
    );
    component.noiDungMoi.set('Tin server');

    component.guiTinNhan();

    expect(tinNhanService.layTheoPhongChat).toHaveBeenCalledTimes(1);
    expect(component.danhSachTinNhan()[0].noiDung).toBe('Tin server');
  });

  it('keeps location sending available while a text send is pending', () => {
    tinNhanService.guiTinNhanText.mockReturnValue(NEVER);
    component.noiDungMoi.set('Tin dang gui');

    component.guiTinNhan();

    expect(component.isSendingText()).toBe(true);
    expect(component.isSendingLocation()).toBe(false);
  });

  it('resets text sending state when sending text fails', () => {
    tinNhanService.guiTinNhanText.mockReturnValue(throwError(() => ({ message: 'Loi gui text' })));
    component.noiDungMoi.set('Tin loi');

    component.guiTinNhan();

    expect(component.isSendingText()).toBe(false);
    expect(component.isSendingLocation()).toBe(false);
    expect(component.errorMessage()).toBe('Loi gui text');
  });

  it('renders Google Maps links for location messages', () => {
    component.danhSachTinNhan.set([
      {
        id: 1,
        phongChatId: 7,
        nguoiGuiId: 5,
        loaiTinNhan: 'LOCATION',
        noiDung: 'Ký túc xá khu A',
        viDo: 10.5,
        kinhDo: 106.5,
      },
    ]);

    fixture.detectChanges();

    const link = fixture.nativeElement.querySelector(
      'a[href="https://www.google.com/maps?q=10.5,106.5"]'
    ) as HTMLAnchorElement;
    expect(link).toBeTruthy();
    expect(link.textContent).toContain('Xem vị trí');
    expect(fixture.nativeElement.textContent).toContain('Tin nhắn vị trí');
    expect(fixture.nativeElement.textContent).not.toContain('10.5');
    expect(fixture.nativeElement.textContent).not.toContain('Ký túc xá khu A');
  });

  it('reverse geocodes before sending a location message', () => {
    const originalNavigator = globalThis.navigator;
    Object.defineProperty(globalThis, 'navigator', {
      configurable: true,
      value: {
        userAgent: originalNavigator.userAgent,
        geolocation: {
          getCurrentPosition: (success: PositionCallback) =>
            success({
              coords: {
                latitude: 10.5,
                longitude: 106.5,
              },
            } as unknown as GeolocationPosition),
        },
      },
    });

    component.guiViTri();

    expect(locationLookupService.layDiaChiGanDung).toHaveBeenCalledWith(10.5, 106.5);
    expect(tinNhanService.guiTinNhanViTri).toHaveBeenCalledWith(
      7,
      10.5,
      106.5,
      'Ký túc xá khu A'
    );
    Object.defineProperty(globalThis, 'navigator', {
      configurable: true,
      value: originalNavigator,
    });
  });

  it('updates the chat DOM immediately after sending a location message', () => {
    const locationMessage = {
      id: 3,
      phongChatId: 7,
      nguoiGuiId: 4,
      loaiTinNhan: 'LOCATION',
      noiDung: 'Ký túc xá khu A',
      viDo: 10.5,
      kinhDo: 106.5,
    };
    tinNhanService.layTheoPhongChat.mockReturnValue(of([locationMessage]));
    tinNhanService.guiTinNhanViTri.mockReturnValue(
      of(locationMessage)
    );
    Object.defineProperty(globalThis, 'navigator', {
      configurable: true,
      value: {
        userAgent: globalThis.navigator.userAgent,
        geolocation: {
          getCurrentPosition: (success: PositionCallback) =>
            success({
              coords: {
                latitude: 10.5,
                longitude: 106.5,
              },
            } as unknown as GeolocationPosition),
        },
      },
    });

    component.guiViTri();

    expect(fixture.nativeElement.textContent).toContain('Tin nhắn vị trí');
    expect(fixture.nativeElement.querySelector('a[href="https://www.google.com/maps?q=10.5,106.5"]')).toBeTruthy();
  });

  it('reloads messages from the server after sending location successfully', () => {
    tinNhanService.layTheoPhongChat.mockClear();
    tinNhanService.layTheoPhongChat
      .mockReturnValue(
        of([
          {
            id: 3,
            phongChatId: 7,
            nguoiGuiId: 4,
            loaiTinNhan: 'LOCATION',
            noiDung: 'Ký túc xá khu A',
            viDo: 10.5,
            kinhDo: 106.5,
          },
        ])
      );
    tinNhanService.guiTinNhanViTri.mockReturnValue(
      of({
        id: 3,
        phongChatId: 7,
        nguoiGuiId: 4,
        loaiTinNhan: 'LOCATION',
        noiDung: 'Ký túc xá khu A',
        viDo: 10.5,
        kinhDo: 106.5,
      })
    );
    Object.defineProperty(globalThis, 'navigator', {
      configurable: true,
      value: {
        userAgent: globalThis.navigator.userAgent,
        geolocation: {
          getCurrentPosition: (success: PositionCallback) =>
            success({
              coords: {
                latitude: 10.5,
                longitude: 106.5,
              },
            } as unknown as GeolocationPosition),
        },
      },
    });

    component.guiViTri();

    expect(tinNhanService.layTheoPhongChat).toHaveBeenCalledTimes(1);
    expect(component.danhSachTinNhan()[0].loaiTinNhan).toBe('LOCATION');
  });

  it('renders text messages loaded from the other participant', () => {
    tinNhanService.layTheoPhongChat.mockReturnValue(
      of([
        {
          id: 10,
          phongChatId: 7,
          nguoiGuiId: 5,
          loaiTinNhan: 'TEXT',
          noiDung: 'Tin tu nguoi mua',
        },
      ])
    );

    component.taiTinNhan(true);

    expect(fixture.nativeElement.textContent).toContain('Tin tu nguoi mua');
  });

  it('refreshes the open room and shows incoming text messages', () => {
    vi.useFakeTimers();
    tinNhanService.layTheoPhongChat.mockClear();
    tinNhanService.layTheoPhongChat
      .mockReturnValueOnce(of([]))
      .mockReturnValueOnce(
        of([
          {
            id: 11,
            phongChatId: 7,
            nguoiGuiId: 5,
            loaiTinNhan: 'TEXT',
            noiDung: 'Tin moi tu chu bai',
          },
        ])
      );

    component.ngOnDestroy();
    component.ngOnInit();
    vi.advanceTimersByTime(5000);

    expect(fixture.nativeElement.textContent).toContain('Tin moi tu chu bai');
  });

  it('does not wait indefinitely for reverse geocoding before sending location', () => {
    vi.useFakeTimers();
    locationLookupService.layDiaChiGanDung.mockReturnValue(NEVER);
    Object.defineProperty(globalThis, 'navigator', {
      configurable: true,
      value: {
        userAgent: globalThis.navigator.userAgent,
        geolocation: {
          getCurrentPosition: (success: PositionCallback) =>
            success({
              coords: {
                latitude: 10.5,
                longitude: 106.5,
              },
            } as unknown as GeolocationPosition),
        },
      },
    });

    component.guiViTri();
    vi.advanceTimersByTime(2600);

    expect(tinNhanService.guiTinNhanViTri).toHaveBeenCalledWith(
      7,
      10.5,
      106.5,
      'Vị trí của tôi'
    );
    vi.useRealTimers();
  });

  it('does not send location when browser geolocation is not supported', () => {
    Object.defineProperty(globalThis, 'navigator', {
      configurable: true,
      value: {
        userAgent: globalThis.navigator.userAgent,
      },
    });

    component.guiViTri();

    expect(tinNhanService.guiTinNhanViTri).not.toHaveBeenCalled();
    expect(component.errorMessage()).toContain('không hỗ trợ');
    expect(component.isSendingLocation()).toBe(false);
  });

  it('does not send location outside HTTPS or localhost', () => {
    const getCurrentPosition = vi.fn();
    Object.defineProperty(globalThis, 'navigator', {
      configurable: true,
      value: {
        userAgent: globalThis.navigator.userAgent,
        geolocation: {
          getCurrentPosition,
        },
      },
    });
    Object.defineProperty(window, 'isSecureContext', {
      configurable: true,
      value: false,
    });
    Object.defineProperty(window, 'location', {
      configurable: true,
      value: { hostname: 'example.com' },
    });

    component.guiViTri();

    expect(getCurrentPosition).not.toHaveBeenCalled();
    expect(tinNhanService.guiTinNhanViTri).not.toHaveBeenCalled();
    expect(component.errorMessage()).toContain('HTTPS hoặc localhost');
    expect(component.isSendingLocation()).toBe(false);
  });

  it('does not send location when location permission is denied', () => {
    Object.defineProperty(globalThis, 'navigator', {
      configurable: true,
      value: {
        userAgent: globalThis.navigator.userAgent,
        geolocation: {
          getCurrentPosition: (_success: PositionCallback, error: PositionErrorCallback) =>
            error({
              code: 1,
              message: 'Permission denied',
              PERMISSION_DENIED: 1,
              POSITION_UNAVAILABLE: 2,
              TIMEOUT: 3,
            } as GeolocationPositionError),
        },
      },
    });

    component.guiViTri();

    expect(tinNhanService.guiTinNhanViTri).not.toHaveBeenCalled();
    expect(component.errorMessage()).toContain('cho phép quyền vị trí');
    expect(component.isSendingLocation()).toBe(false);
  });

  it('does not send location when GPS is unavailable', () => {
    Object.defineProperty(globalThis, 'navigator', {
      configurable: true,
      value: {
        userAgent: globalThis.navigator.userAgent,
        geolocation: {
          getCurrentPosition: (_success: PositionCallback, error: PositionErrorCallback) =>
            error({
              code: 2,
              message: 'Position unavailable',
              PERMISSION_DENIED: 1,
              POSITION_UNAVAILABLE: 2,
              TIMEOUT: 3,
            } as GeolocationPositionError),
        },
      },
    });

    component.guiViTri();

    expect(tinNhanService.guiTinNhanViTri).not.toHaveBeenCalled();
    expect(component.errorMessage()).toContain('không khả dụng');
    expect(component.isSendingLocation()).toBe(false);
  });

  it('does not send location when GPS request times out', () => {
    Object.defineProperty(globalThis, 'navigator', {
      configurable: true,
      value: {
        userAgent: globalThis.navigator.userAgent,
        geolocation: {
          getCurrentPosition: (_success: PositionCallback, error: PositionErrorCallback) =>
            error({
              code: 3,
              message: 'Timeout',
              PERMISSION_DENIED: 1,
              POSITION_UNAVAILABLE: 2,
              TIMEOUT: 3,
            } as GeolocationPositionError),
        },
      },
    });

    component.guiViTri();

    expect(tinNhanService.guiTinNhanViTri).not.toHaveBeenCalled();
    expect(component.errorMessage()).toContain('quá thời gian');
    expect(component.isSendingLocation()).toBe(false);
  });

  it('uses a timeout when requesting browser location', () => {
    const getCurrentPosition = vi.fn();
    Object.defineProperty(globalThis, 'navigator', {
      configurable: true,
      value: {
        userAgent: globalThis.navigator.userAgent,
        geolocation: {
          getCurrentPosition,
        },
      },
    });

    component.guiViTri();

    expect(getCurrentPosition).toHaveBeenCalledWith(
      expect.any(Function),
      expect.any(Function),
      expect.objectContaining({
        timeout: 10000,
        enableHighAccuracy: true,
      })
    );
  });
});
