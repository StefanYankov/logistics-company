import {ComponentFixture, TestBed} from '@angular/core/testing';
import {ActivatedRoute, convertToParamMap, provideRouter, Router} from '@angular/router';
import {Observable, of, throwError} from 'rxjs';
import type {Mock} from 'vitest';

import {
  CityAPIService,
  CompanyAPIService,
  OfficeAPIService,
  OfficeDto,
  OfficeViewDto,
  OperatingHourDto,
  Pageable,
  PageCityViewDto,
  PageCompanyViewDto
} from '../../../api';
import {OfficeEdit} from './office-edit';

type GetOfficeByIdFn = (id: number) => Observable<OfficeViewDto>;
type UpdateOfficeFn = (
  id: number,
  request: OfficeDto
) => Observable<OfficeViewDto>;
type GetAllCitiesFn = (
  pageable: Pageable
) => Observable<PageCityViewDto>;
type GetAllCompaniesFn = (
  pageable: Pageable
) => Observable<PageCompanyViewDto>;

interface OfficeApiMock {
  getOfficeById: Mock<GetOfficeByIdFn>;
  updateOffice: Mock<UpdateOfficeFn>;
}

interface CityApiMock {
  getAllCities: Mock<GetAllCitiesFn>;
}

interface CompanyApiMock {
  getAllCompanies: Mock<GetAllCompaniesFn>;
}

describe('OfficeEdit', () => {
  let component: OfficeEdit;
  let fixture: ComponentFixture<OfficeEdit>;
  let router: Router;
  let mockOfficeApi: OfficeApiMock;
  let mockCityApi: CityApiMock;
  let mockCompanyApi: CompanyApiMock;

  const mockOffice: OfficeViewDto = {
    id: 1,
    companyId: 1,
    cityName: 'Sofia',
    cityPostcode: '1000',
    fullAddress: 'Test Street, Sofia, 1000',
    operatingHours: [
      {
        dayOfWeek: 'MONDAY',
        openTime: '09:00',
        closeTime: '18:00',
        isClosed: false
      }
    ]
  };

  beforeEach(async () => {
    // Arrange
    mockOfficeApi = {
      getOfficeById: vi.fn().mockReturnValue(of(mockOffice)),
      updateOffice: vi.fn().mockReturnValue(of(mockOffice))
    };
    mockCityApi = {
      getAllCities: vi.fn().mockReturnValue(of({
        content: [{id: 1, name: 'Sofia', postcode: '1000'}]
      }))
    };
    mockCompanyApi = {
      getAllCompanies: vi.fn().mockReturnValue(of({
        content: []
      }))
    };

    await TestBed.configureTestingModule({
      imports: [OfficeEdit],
      providers: [
        provideRouter([]),
        {provide: OfficeAPIService, useValue: mockOfficeApi},
        {provide: CityAPIService, useValue: mockCityApi},
        {provide: CompanyAPIService, useValue: mockCompanyApi},
        {
          provide: ActivatedRoute,
          useValue: {
            paramMap: of(convertToParamMap({id: '1'}))
          }
        }
      ]
    }).compileComponents();

    fixture = TestBed.createComponent(OfficeEdit);
    component = fixture.componentInstance;
    router = TestBed.inject(Router);
    vi.spyOn(router, 'navigate').mockResolvedValue(true);
  });

  it('should load office data and populate operating hours', async () => {
    // Act
    fixture.detectChanges();
    await fixture.whenStable();

    // Assert
    expect(component.isLoading()).toBe(false);
    expect(mockOfficeApi.getOfficeById).toHaveBeenCalledWith(1);
    expect(component.officeForm.get('address.street')?.value)
      .toBe('Test Street');
    expect(component.operatingHours.length).toBe(1);
    expect(component.operatingHours.at(0).getRawValue())
      .toEqual({
        dayOfWeek: 'MONDAY',
        openTime: '09:00',
        closeTime: '18:00',
        isClosed: false
      });
  });

  it('should submit operating hours as an array', async () => {
    // Arrange
    fixture.detectChanges();
    await fixture.whenStable();
    component.officeForm.patchValue({
      companyId: 1,
      address: {
        cityId: 1,
        street: 'New Street'
      }
    });

    // Act
    component.onSubmit();

    // Assert
    expect(mockOfficeApi.updateOffice).toHaveBeenCalledOnce();
    const payload = mockOfficeApi.updateOffice.mock.calls[0][1];
    expect(Array.isArray(payload.operatingHours)).toBe(true);
    expect(payload.operatingHours).toEqual<OperatingHourDto[]>([
      {
        dayOfWeek: 'MONDAY',
        openTime: '09:00',
        closeTime: '18:00',
        isClosed: false
      }
    ]);
    expect(router.navigate)
      .toHaveBeenCalledWith(['/app/admin/offices']);
  });

  it('should add and remove an operating-hour row', () => {
    // Act
    component.addOperatingHour();

    // Assert
    expect(component.operatingHours.length).toBe(1);

    // Act
    component.removeOperatingHour(0);

    // Assert
    expect(component.operatingHours.length).toBe(0);
  });

  it('should mark the form as touched and skip the API when invalid', () => {
    // Act
    component.onSubmit();

    // Assert
    expect(component.officeForm.get('companyId')?.touched).toBe(true);
    expect(component.officeForm.get('address.cityId')?.touched).toBe(true);
    expect(mockOfficeApi.updateOffice).not.toHaveBeenCalled();
  });

  it('should display the server detail when update fails', async () => {
    // Arrange
    fixture.detectChanges();
    await fixture.whenStable();
    mockOfficeApi.updateOffice.mockReturnValue(
      throwError(() => ({error: {detail: 'Office update failed'}}))
    );
    component.officeForm.patchValue({
      companyId: 1,
      address: {
        cityId: 1,
        street: 'New Street'
      }
    });

    // Act
    component.onSubmit();

    // Assert
    expect(component.errorMessage()).toBe('Office update failed');
    expect(component.isSubmitting()).toBe(false);
    expect(router.navigate).not.toHaveBeenCalled();
  });
});
