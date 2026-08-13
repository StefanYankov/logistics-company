import {ComponentFixture, TestBed} from '@angular/core/testing';
import {ClientRegistration} from './client-registration';
import {provideRouter} from '@angular/router';
import {
  CityAPIService,
  ClientAPIService,
  OfficeAPIService,
  PricingAPIService,
  ServiceCatalogAPIService,
  ShipmentAPIService
} from '../../../api';
import {AuthService} from '../../../shared/auth.service';
import {of} from 'rxjs';

describe('ClientRegistration', () => {
  let component: ClientRegistration;
  let fixture: ComponentFixture<ClientRegistration>;

  let mockClientApi: { getMyProfile: ReturnType<typeof vi.fn>; updateMyProfile: ReturnType<typeof vi.fn>; };
  let mockOfficeApi: { getAllOffices: ReturnType<typeof vi.fn>; };
  let mockCityApi: { getAllCities: ReturnType<typeof vi.fn>; };
  let mockShipmentApi: { registerShipment: ReturnType<typeof vi.fn>; };
  let mockServiceCatalogApi: { getAllServices: ReturnType<typeof vi.fn>; };
  let mockPricingApi: { getActivePricingConfig: ReturnType<typeof vi.fn>; };
  let mockAuthService: { getDecodedToken: ReturnType<typeof vi.fn>; };

  beforeEach(async () => {
    mockClientApi = { getMyProfile: vi.fn(), updateMyProfile: vi.fn() };
    mockOfficeApi = { getAllOffices: vi.fn() };
    mockCityApi = { getAllCities: vi.fn() };
    mockShipmentApi = { registerShipment: vi.fn() };
    mockServiceCatalogApi = { getAllServices: vi.fn() };
    mockPricingApi = { getActivePricingConfig: vi.fn() };
    mockAuthService = { getDecodedToken: vi.fn().mockReturnValue({ userId: 'client-123', role: 'ROLE_CLIENT' }) };

    await TestBed.configureTestingModule({
      imports: [ClientRegistration],
      providers: [
        provideRouter([{ path: 'app', children: [] }]),
        { provide: ClientAPIService, useValue: mockClientApi },
        { provide: OfficeAPIService, useValue: mockOfficeApi },
        { provide: CityAPIService, useValue: mockCityApi },
        { provide: ShipmentAPIService, useValue: mockShipmentApi },
        { provide: ServiceCatalogAPIService, useValue: mockServiceCatalogApi },
        { provide: PricingAPIService, useValue: mockPricingApi },
        { provide: AuthService, useValue: mockAuthService }
      ]
    }).compileComponents();

    fixture = TestBed.createComponent(ClientRegistration);
    component = fixture.componentInstance;
  });

  const setupDefaultMockResponses = () => {
    mockClientApi.getMyProfile.mockReturnValue(of({ firstName: 'Stefan', lastName: 'Yankov', phoneNumber: '+359888111222' }));
    mockOfficeApi.getAllOffices.mockReturnValue(of({ content: [] }));
    mockCityApi.getAllCities.mockReturnValue(of({ content: [] }));
    mockServiceCatalogApi.getAllServices.mockReturnValue(of([]));
    mockPricingApi.getActivePricingConfig.mockReturnValue(of({ basePrice: 5, pricePerKg: 1, addressSurcharge: 3 }));
  };

  it('should initialize profile and load lookup data into signals', async () => {
    setupDefaultMockResponses();

    fixture.detectChanges();
    await fixture.whenStable();
    fixture.detectChanges();

    expect(component).toBeTruthy();
    expect(component.isLoadingLookups()).toBe(false);
    expect(component.loggedInUserId).toBe('client-123');
    expect(component.senderProfileForm.get('firstName')?.value).toBe('Stefan');
  });
  it('should toggle origin validation cleanly without side-effect event loops', async () => {
    setupDefaultMockResponses();

    fixture.detectChanges();
    await fixture.whenStable();

    expect(component.registerForm.get('originOfficeId')?.validator).toBeTruthy();
    expect(component.registerForm.get('originCityId')?.validator).toBeNull();

    component.registerForm.patchValue({ originType: 'ADDRESS' });
    fixture.detectChanges();

    expect(component.registerForm.get('originOfficeId')?.value).toBeNull();
    expect(component.registerForm.get('originOfficeId')?.validator).toBeNull();
    expect(component.registerForm.get('originCityId')?.validator).toBeTruthy();
  });

  it('should invalidate receiver details fields when formatting regex criteria fail', async () => {
    setupDefaultMockResponses();

    fixture.detectChanges();
    await fixture.whenStable();

    const nameCtrl = component.registerForm.get('receiverName');
    const phoneCtrl = component.registerForm.get('receiverPhone');

    expect(nameCtrl?.valid).toBe(false);
    expect(phoneCtrl?.valid).toBe(false);

    phoneCtrl?.setValue('bad-phone-format');
    fixture.detectChanges();
    expect(phoneCtrl?.valid).toBe(false);

    nameCtrl?.setValue('Jane Doe');
    phoneCtrl?.setValue('+359888123456');
    fixture.detectChanges();

    expect(nameCtrl?.valid).toBe(true);
    expect(phoneCtrl?.valid).toBe(true);
  });

  it('should calculate percentage add-ons from the configured base price', () => {
    // Arrange
    component.pricingConfig.set({
      basePrice: 5,
      pricePerKg: 1,
      addressSurcharge: 3
    });
    component.availableServices.set([
      {
        id: 1,
        name: 'Fragile',
        pricingType: 'FIXED_AMOUNT',
        pricingValue: 3
      },
      {
        id: 5,
        name: 'Heavy Duty Oversize',
        pricingType: 'PERCENTAGE_OF_BASE',
        pricingValue: 0.25
      }
    ]);
    component.weight.set(2);
    component.destinationType.set('OFFICE');
    component.selectedServiceIds.set(new Set([1, 5]));

    // Act
    const result = component.estimatedPrice();

    // Assert
    expect(result).toBe(11.25);
  });

  it('should calculate the same price regardless of add-on selection order', () => {
    // Arrange
    component.pricingConfig.set({
      basePrice: 5,
      pricePerKg: 1,
      addressSurcharge: 3
    });
    component.availableServices.set([
      {
        id: 1,
        name: 'Fragile',
        pricingType: 'FIXED_AMOUNT',
        pricingValue: 3
      },
      {
        id: 5,
        name: 'Heavy Duty Oversize',
        pricingType: 'PERCENTAGE_OF_BASE',
        pricingValue: 0.25
      }
    ]);
    component.weight.set(2);
    component.destinationType.set('ADDRESS');

    // Act
    component.selectedServiceIds.set(new Set([1, 5]));
    const firstResult = component.estimatedPrice();

    component.selectedServiceIds.set(new Set([5, 1]));
    const secondResult = component.estimatedPrice();

    // Assert
    expect(firstResult).toBe(14.25);
    expect(secondResult).toBe(firstResult);
  });
});
