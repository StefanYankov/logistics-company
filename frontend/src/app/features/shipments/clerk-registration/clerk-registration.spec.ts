import {HttpErrorResponse} from '@angular/common/http';
import {ComponentFixture, TestBed} from '@angular/core/testing';
import {provideRouter, Router} from '@angular/router';
import {of, throwError} from 'rxjs';
import type {Mock} from 'vitest';

import {
  CityAPIService,
  ClientAPIService,
  ClientQuickRegistrationRequest,
  ClientViewDto,
  OfficeAPIService,
  PageCityViewDto,
  PageClientViewDto,
  PageOfficeViewDto,
  PricingAPIService,
  PricingConfigViewDto,
  ServiceCatalogAPIService,
  ServiceCatalogViewDto,
  ShipmentAPIService,
  ShipmentCreationDto,
  StaffShipmentViewDto
} from '../../../api';
import {ClerkRegistration} from './clerk-registration';

interface ClientApiMock {
  searchClients: Mock;
  quickRegisterClient: Mock;
}

interface OfficeApiMock {
  getAllOffices: Mock;
}

interface CityApiMock {
  getAllCities: Mock;
}

interface ShipmentApiMock {
  registerShipment: Mock;
}

interface ServiceCatalogApiMock {
  getAllServices: Mock;
}

interface PricingApiMock {
  getActivePricingConfig: Mock;
}

describe('ClerkRegistration', () => {
  let component: ClerkRegistration;
  let fixture: ComponentFixture<ClerkRegistration>;
  let router: Router;

  let mockClientApi: ClientApiMock;
  let mockOfficeApi: OfficeApiMock;
  let mockCityApi: CityApiMock;
  let mockShipmentApi: ShipmentApiMock;
  let mockServiceCatalogApi: ServiceCatalogApiMock;
  let mockPricingApi: PricingApiMock;

  beforeEach(async () => {
    // Arrange
    mockClientApi = {
      searchClients: vi.fn(),
      quickRegisterClient: vi.fn()
    };
    mockOfficeApi = {
      getAllOffices: vi.fn()
    };
    mockCityApi = {
      getAllCities: vi.fn()
    };
    mockShipmentApi = {
      registerShipment: vi.fn()
    };
    mockServiceCatalogApi = {
      getAllServices: vi.fn()
    };
    mockPricingApi = {
      getActivePricingConfig: vi.fn()
    };

    configureDefaultApiResponses();

    await TestBed.configureTestingModule({
      imports: [ClerkRegistration],
      providers: [
        provideRouter([
          {
            path: 'app/shipments',
            children: []
          }
        ]),
        {provide: ClientAPIService, useValue: mockClientApi},
        {provide: OfficeAPIService, useValue: mockOfficeApi},
        {provide: CityAPIService, useValue: mockCityApi},
        {provide: ShipmentAPIService, useValue: mockShipmentApi},
        {provide: ServiceCatalogAPIService, useValue: mockServiceCatalogApi},
        {provide: PricingAPIService, useValue: mockPricingApi}
      ]
    }).compileComponents();

    fixture = TestBed.createComponent(ClerkRegistration);
    component = fixture.componentInstance;
    router = TestBed.inject(Router);

    vi.spyOn(router, 'navigate').mockResolvedValue(true);
  });

  it('should initialize and load lookup data', async () => {
    // Act
    await initializeComponent();

    // Assert
    expect(component).toBeTruthy();
    expect(component.isLoadingLookups()).toBe(false);
    expect(mockOfficeApi.getAllOffices).toHaveBeenCalledOnce();
    expect(mockCityApi.getAllCities).toHaveBeenCalledOnce();
    expect(mockServiceCatalogApi.getAllServices).toHaveBeenCalledOnce();
    expect(mockPricingApi.getActivePricingConfig).toHaveBeenCalledOnce();
  });

  it('should clear the selected sender and invalidate the sender control', async () => {
    // Arrange
    await initializeComponent();
    component.registerForm.patchValue({
      senderId: '123',
      selectedSenderDisplay: 'John Doe'
    });

    // Act
    component.clearSender();

    // Assert
    expect(component.registerForm.get('senderId')?.value).toBe('');
    expect(component.registerForm.get('selectedSenderDisplay')?.value).toBe('');
    expect(component.registerForm.get('senderId')?.valid).toBe(false);
  });

  describe('Quick Registration Flow', () => {
    beforeEach(async () => {
      // Arrange
      await initializeComponent();
    });

    it('should prefill the phone number when search text is a phone number', () => {
      // Arrange
      component.registerForm.patchValue({senderSearchTerm: '0888123456'});

      // Act
      component.openQuickRegister();

      // Assert
      expect(component.showQuickRegister()).toBe(true);
      expect(component.quickRegisterForm.get('phoneNumber')?.value)
        .toBe('0888123456');
    });

    it('should not prefill the phone number when search text is a name', () => {
      // Arrange
      component.registerForm.patchValue({senderSearchTerm: 'John'});

      // Act
      component.openQuickRegister();

      // Assert
      expect(component.showQuickRegister()).toBe(true);
      expect(component.quickRegisterForm.get('phoneNumber')?.value).toBe('');
    });

    it('should cancel quick registration and reset its state', () => {
      // Arrange
      component.showQuickRegister.set(true);
      component.quickRegisterForm.patchValue({firstName: 'Test'});
      component.quickRegisterError.set('Some error');

      // Act
      component.cancelQuickRegister();

      // Assert
      expect(component.showQuickRegister()).toBe(false);
      expect(component.quickRegisterForm.get('firstName')?.value).toBeNull();
      expect(component.quickRegisterError()).toBeNull();
    });

    it('should register and select a new walk-in client', () => {
      // Arrange
      const newClient: ClientViewDto = {
        id: 'new-uuid',
        firstName: 'Jane',
        lastName: 'Doe',
        phoneNumber: '0888111222'
      };
      const expectedRequest: ClientQuickRegistrationRequest = {
        firstName: 'Jane',
        lastName: 'Doe',
        phoneNumber: '0888111222',
        email: undefined
      };

      mockClientApi.quickRegisterClient.mockReturnValue(of(newClient));
      component.showQuickRegister.set(true);
      component.quickRegisterForm.patchValue({
        firstName: 'Jane',
        lastName: 'Doe',
        phoneNumber: '0888111222'
      });

      // Act
      component.onQuickRegisterSubmit();

      // Assert
      expect(mockClientApi.quickRegisterClient).toHaveBeenCalledWith(expectedRequest);
      expect(component.isQuickRegistering()).toBe(false);
      expect(component.showQuickRegister()).toBe(false);
      expect(component.registerForm.get('senderId')?.value).toBe('new-uuid');
      expect(component.registerForm.get('selectedSenderDisplay')?.value)
        .toBe('Jane Doe (0888111222)');
    });

    it('should display the server detail when quick registration conflicts', () => {
      // Arrange
      const error = new HttpErrorResponse({
        status: 409,
        error: {
          errorCode: 'PHONE_DUPLICATE',
          detail: 'Phone already exists'
        }
      });

      mockClientApi.quickRegisterClient.mockReturnValue(throwError(() => error));
      component.showQuickRegister.set(true);
      component.quickRegisterForm.patchValue({
        firstName: 'Jane',
        lastName: 'Doe',
        phoneNumber: '0888111222'
      });

      // Act
      component.onQuickRegisterSubmit();

      // Assert
      expect(component.isQuickRegistering()).toBe(false);
      expect(component.showQuickRegister()).toBe(true);
      expect(component.quickRegisterError()).toBe('Phone already exists');
    });

    it('should not call the API when quick-registration data is invalid', () => {
      // Arrange
      component.quickRegisterForm.reset();

      // Act
      component.onQuickRegisterSubmit();

      // Assert
      expect(mockClientApi.quickRegisterClient).not.toHaveBeenCalled();
      expect(component.quickRegisterForm.get('firstName')?.touched).toBe(true);
      expect(component.quickRegisterForm.get('phoneNumber')?.touched).toBe(true);
    });
  });

  describe('Estimated Price', () => {
    it('should calculate percentage add-ons from the configured base price', () => {
      // Arrange
      configurePricingScenario();
      component.weight.set(2);
      component.destinationType.set('OFFICE');
      component.selectedServiceIds.set([1, 5]);

      // Act
      const result = component.estimatedPrice();

      // Assert
      expect(result).toBe(11.25);
    });

    it('should include the address surcharge for address delivery', () => {
      // Arrange
      configurePricingScenario();
      component.weight.set(2);
      component.destinationType.set('ADDRESS');
      component.selectedServiceIds.set([]);

      // Act
      const result = component.estimatedPrice();

      // Assert
      expect(result).toBe(10);
    });

    it('should produce the same total regardless of add-on selection order', () => {
      // Arrange
      configurePricingScenario();
      component.weight.set(2);
      component.destinationType.set('ADDRESS');

      // Act
      component.selectedServiceIds.set([1, 5]);
      const firstResult = component.estimatedPrice();
      component.selectedServiceIds.set([5, 1]);
      const secondResult = component.estimatedPrice();

      // Assert
      expect(firstResult).toBe(14.25);
      expect(secondResult).toBe(firstResult);
    });
  });

  describe('Shipment Registration', () => {
    it('should submit a valid office-delivery shipment', async () => {
      // Arrange
      await initializeComponent();
      const registeredShipment: StaffShipmentViewDto = {};
      mockShipmentApi.registerShipment.mockReturnValue(of(registeredShipment));
      component.registerForm.patchValue({
        senderId: 'sender-uuid',
        selectedSenderDisplay: 'John Doe',
        receiverName: 'Jane Doe',
        receiverPhone: '0888123456',
        destinationType: 'OFFICE',
        deliveryOfficeId: 2,
        type: ShipmentCreationDto.TypeEnum.Parcel,
        weight: 2,
        paidBy: ShipmentCreationDto.PaidByEnum.Sender
      });
      component.selectedServiceIds.set([1, 5]);

      // Act
      component.onSubmit();

      // Assert
      expect(mockShipmentApi.registerShipment).toHaveBeenCalledOnce();
      expect(mockShipmentApi.registerShipment.mock.calls[0][0]).toEqual({
        senderId: 'sender-uuid',
        receiverName: 'Jane Doe',
        receiverPhone: '0888123456',
        receiverEmail: undefined,
        type: ShipmentCreationDto.TypeEnum.Parcel,
        weight: 2,
        paidBy: ShipmentCreationDto.PaidByEnum.Sender,
        selectedServiceIds: [1, 5],
        originOfficeId: 1,
        deliveryOfficeId: 2
      });
      expect(router.navigate).toHaveBeenCalledWith(['/app/shipments']);
      expect(component.isSubmitting()).toBe(false);
    });

    it('should not submit when the shipment form is invalid', () => {
      // Act
      component.onSubmit();

      // Assert
      expect(mockShipmentApi.registerShipment).not.toHaveBeenCalled();
      expect(component.registerForm.get('senderId')?.touched).toBe(true);
      expect(component.registerForm.get('receiverName')?.touched).toBe(true);
    });
  });

  async function initializeComponent(): Promise<void> {
    fixture.detectChanges();
    await fixture.whenStable();
    fixture.detectChanges();
  }

  function configureDefaultApiResponses(): void {
    const emptyClientPage: PageClientViewDto = {content: []};
    const emptyOfficePage: PageOfficeViewDto = {content: []};
    const emptyCityPage: PageCityViewDto = {content: []};
    const services: ServiceCatalogViewDto[] = [];
    const pricingConfig: PricingConfigViewDto = {
      basePrice: 5,
      pricePerKg: 1,
      addressSurcharge: 3
    };

    mockClientApi.searchClients.mockReturnValue(of(emptyClientPage));
    mockClientApi.quickRegisterClient.mockReturnValue(of({}));
    mockOfficeApi.getAllOffices.mockReturnValue(of(emptyOfficePage));
    mockCityApi.getAllCities.mockReturnValue(of(emptyCityPage));
    mockServiceCatalogApi.getAllServices.mockReturnValue(of(services));
    mockPricingApi.getActivePricingConfig.mockReturnValue(of(pricingConfig));
  }

  function configurePricingScenario(): void {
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
  }
});
