import { ComponentFixture, TestBed } from '@angular/core/testing';

import { SanPhamDetail } from './san-pham-detail';

describe('SanPhamDetail', () => {
  let component: SanPhamDetail;
  let fixture: ComponentFixture<SanPhamDetail>;

  beforeEach(async () => {
    await TestBed.configureTestingModule({
      imports: [SanPhamDetail],
    }).compileComponents();

    fixture = TestBed.createComponent(SanPhamDetail);
    component = fixture.componentInstance;
    await fixture.whenStable();
  });

  it('should create', () => {
    expect(component).toBeTruthy();
  });
});
