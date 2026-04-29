import { ComponentFixture, TestBed } from '@angular/core/testing';

import { SanPhamList } from './san-pham-list';

describe('SanPhamList', () => {
  let component: SanPhamList;
  let fixture: ComponentFixture<SanPhamList>;

  beforeEach(async () => {
    await TestBed.configureTestingModule({
      imports: [SanPhamList],
    }).compileComponents();

    fixture = TestBed.createComponent(SanPhamList);
    component = fixture.componentInstance;
    await fixture.whenStable();
  });

  it('should create', () => {
    expect(component).toBeTruthy();
  });
});
