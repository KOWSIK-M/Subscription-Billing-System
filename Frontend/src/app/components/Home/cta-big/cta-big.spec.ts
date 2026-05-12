import { ComponentFixture, TestBed } from '@angular/core/testing';

import { CtaBig } from './cta-big';

describe('CtaBig', () => {
  let component: CtaBig;
  let fixture: ComponentFixture<CtaBig>;

  beforeEach(async () => {
    await TestBed.configureTestingModule({
      imports: [CtaBig],
    }).compileComponents();

    fixture = TestBed.createComponent(CtaBig);
    component = fixture.componentInstance;
    await fixture.whenStable();
  });

  it('should create', () => {
    expect(component).toBeTruthy();
  });
});
