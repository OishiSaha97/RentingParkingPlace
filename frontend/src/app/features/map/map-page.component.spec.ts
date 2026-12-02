import { ComponentFixture, TestBed } from '@angular/core/testing';
import { provideHttpClient } from '@angular/common/http';
import { provideHttpClientTesting } from '@angular/common/http/testing';
import { provideRouter } from '@angular/router';
import { provideAnimationsAsync } from '@angular/platform-browser/animations/async';
import { of } from 'rxjs';
import { MapPageComponent } from './map-page.component';
import { LotService } from './lot.service';

describe('MapPageComponent', () => {
  let component: MapPageComponent;
  let fixture: ComponentFixture<MapPageComponent>;
  let lotServiceSpy: jasmine.SpyObj<LotService>;

  beforeEach(async () => {
    lotServiceSpy = jasmine.createSpyObj('LotService', ['searchLots']);
    lotServiceSpy.searchLots.and.returnValue(
      of({
        content: [
          {
            id: 1,
            name: 'Central Lot',
            address: 'Main 1',
            city: 'Berlin',
            latitude: 52.52,
            longitude: 13.405,
            pricePerHour: 2.5,
            covered: true,
            evCharging: true,
            open24h: true,
            distanceKm: 0.4,
            totalSlots: 10,
            availableSlotsNow: 8
          }
        ],
        page: 0,
        size: 10,
        totalElements: 1,
        totalPages: 1
      })
    );

    await TestBed.configureTestingModule({
      imports: [MapPageComponent],
      providers: [
        provideHttpClient(),
        provideHttpClientTesting(),
        provideRouter([]),
        provideAnimationsAsync(),
        { provide: LotService, useValue: lotServiceSpy }
      ]
    }).compileComponents();

    fixture = TestBed.createComponent(MapPageComponent);
    component = fixture.componentInstance;
    fixture.detectChanges();
  });

  it('should load lots on init and classify availability', () => {
    expect(lotServiceSpy.searchLots).toHaveBeenCalled();
    expect(component.lots().length).toBe(1);
    expect(component.availabilityClass(component.lots()[0])).toBe('high');
  });

  it('should reset filters and reload', () => {
    component.coveredOnly = true;
    component.q = 'Test';
    component.resetFilters();
    expect(component.coveredOnly).toBeFalse();
    expect(component.q).toBe('');
    expect(lotServiceSpy.searchLots).toHaveBeenCalledTimes(2);
  });
});
