import {CommonModule} from '@angular/common';
import {Component, inject, OnInit, signal} from '@angular/core';
import {FormArray, FormControl, FormGroup, ReactiveFormsModule, Validators} from '@angular/forms';
import {ActivatedRoute, Router, RouterModule} from '@angular/router';
import {forkJoin, of} from 'rxjs';
import {catchError, switchMap, tap} from 'rxjs/operators';

import {
  CityAPIService,
  CityViewDto,
  CompanyAPIService,
  CompanyViewDto,
  OfficeAPIService,
  OfficeDto,
  OfficeViewDto,
  OperatingHourDto,
  OperatingHourViewDto
} from '../../../api';

type OperatingHourForm = FormGroup<{
  dayOfWeek: FormControl<OperatingHourDto.DayOfWeekEnum>;
  openTime: FormControl<string>;
  closeTime: FormControl<string>;
  isClosed: FormControl<boolean>;
}>;

@Component({
  selector: 'app-office-edit',
  standalone: true,
  imports: [CommonModule, ReactiveFormsModule, RouterModule],
  templateUrl: './office-edit.html',
  styleUrl: './office-edit.css'
})
export class OfficeEdit implements OnInit {
  private readonly officeApi = inject(OfficeAPIService);
  private readonly cityApi = inject(CityAPIService);
  private readonly companyApi = inject(CompanyAPIService);
  private readonly router = inject(Router);
  private readonly route = inject(ActivatedRoute);

  readonly officeId = signal<number | null>(null);
  readonly cities = signal<CityViewDto[]>([]);
  readonly companies = signal<CompanyViewDto[]>([]);
  readonly isLoading = signal(true);
  readonly isSubmitting = signal(false);
  readonly errorMessage = signal<string | null>(null);

  readonly operatingHours = new FormArray<OperatingHourForm>([]);

  readonly officeForm = new FormGroup({
    companyId: new FormControl<number | null>(null, Validators.required),
    address: new FormGroup({
      cityId: new FormControl<number | null>(null, Validators.required),
      street: new FormControl('', {
        nonNullable: true,
        validators: Validators.required
      })
    }),
    operatingHours: this.operatingHours
  });

  ngOnInit(): void {
    this.route.paramMap.pipe(
      switchMap(params => {
        const id = params.get('id');

        if (!id) {
          this.errorMessage.set('No office ID provided.');
          this.isLoading.set(false);
          return of(null);
        }

        const officeId = Number(id);
        this.officeId.set(officeId);

        return forkJoin({
          office: this.officeApi.getOfficeById(officeId),
          cities: this.cityApi.getAllCities({page: 0, size: 500}),
          companies: this.companyApi.getAllCompanies({page: 0, size: 100})
        });
      }),
      catchError(() => {
        this.errorMessage.set('Failed to load office data.');
        this.isLoading.set(false);
        return of(null);
      })
    ).subscribe(result => {
      if (!result) {
        return;
      }

      this.cities.set(result.cities.content ?? []);
      this.companies.set(result.companies.content ?? []);
      this.populateForm(result.office);
      this.isLoading.set(false);
    });
  }

  addOperatingHour(
    hour?: OperatingHourDto | OperatingHourViewDto
  ): void {
    const dayOfWeek = hour?.dayOfWeek
      ?? OperatingHourDto.DayOfWeekEnum.Monday;

    const hourForm: OperatingHourForm = new FormGroup({
      dayOfWeek: new FormControl(dayOfWeek, {nonNullable: true}),
      openTime: new FormControl(hour?.openTime ?? '09:00', {
        nonNullable: true,
        validators: Validators.required
      }),
      closeTime: new FormControl(hour?.closeTime ?? '18:00', {
        nonNullable: true,
        validators: Validators.required
      }),
      isClosed: new FormControl(hour?.isClosed ?? false, {
        nonNullable: true
      })
    });

    this.operatingHours.push(hourForm);
  }

  removeOperatingHour(index: number): void {
    this.operatingHours.removeAt(index);
  }

  onSubmit(): void {
    if (this.officeForm.invalid) {
      this.officeForm.markAllAsTouched();
      return;
    }

    const officeId = this.officeId();
    const formValue = this.officeForm.getRawValue();

    if (
      officeId === null
      || formValue.companyId === null
      || formValue.address.cityId === null
    ) {
      this.errorMessage.set('Required office data is missing.');
      return;
    }

    this.isSubmitting.set(true);
    this.errorMessage.set(null);

    const operatingHours: OperatingHourDto[] =
      formValue.operatingHours.map(hour => ({
        dayOfWeek: hour.dayOfWeek,
        openTime: hour.openTime,
        closeTime: hour.closeTime,
        isClosed: hour.isClosed
      }));

    const payload: OfficeDto = {
      companyId: formValue.companyId,
      address: {
        cityId: formValue.address.cityId,
        street: formValue.address.street
      },
      operatingHours
    };

    this.officeApi.updateOffice(officeId, payload).pipe(
      tap(() => {
        this.isSubmitting.set(false);
        void this.router.navigate(['/app/admin/offices']);
      }),
      catchError(error => {
        this.errorMessage.set(
          error.error?.detail ?? 'Failed to update office.'
        );
        this.isSubmitting.set(false);
        return of(null);
      })
    ).subscribe();
  }

  private populateForm(office: OfficeViewDto): void {
    const city = this.cities().find(candidate =>
      candidate.name === office.cityName
      && candidate.postcode === office.cityPostcode
    );

    this.officeForm.patchValue({
      companyId: office.companyId,
      address: {
        cityId: city?.id,
        street: office.fullAddress?.split(',')[0] ?? ''
      }
    });

    this.operatingHours.clear();
    office.operatingHours?.forEach(hour => this.addOperatingHour(hour));
  }
}
