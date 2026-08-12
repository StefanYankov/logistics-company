import {ComponentFixture, TestBed} from '@angular/core/testing';
import {provideRouter} from '@angular/router';

import {AuthService} from '../../auth.service';
import {AuthenticatedHeader} from './authenticated-header';

interface AuthServiceMock {
  isLoggedIn: ReturnType<typeof vi.fn>;
  hasRole: ReturnType<typeof vi.fn>;
  logout: ReturnType<typeof vi.fn>;
}

describe('AuthenticatedHeader', () => {
  let component: AuthenticatedHeader;
  let fixture: ComponentFixture<AuthenticatedHeader>;
  let mockAuthService: AuthServiceMock;

  beforeEach(async () => {
    // Arrange
    mockAuthService = {
      isLoggedIn: vi.fn(),
      hasRole: vi.fn(),
      logout: vi.fn()
    };

    await TestBed.configureTestingModule({
      imports: [AuthenticatedHeader],
      providers: [
        provideRouter([]),
        {
          provide: AuthService,
          useValue: mockAuthService
        }
      ]
    }).compileComponents();

    fixture = TestBed.createComponent(AuthenticatedHeader);
    component = fixture.componentInstance;
  });

  it('should create', () => {
    // Act and Assert
    expect(component).toBeTruthy();
  });

  it('should display client navigation for a client', () => {
    // Arrange
    mockAuthService.hasRole.mockImplementation(
      (role: string): boolean => role === 'ROLE_CLIENT'
    );

    // Act
    fixture.detectChanges();

    // Assert
    const compiled = fixture.nativeElement as HTMLElement;

    expect(
      compiled.querySelector('a[routerLink="/app"]')
    ).not.toBeNull();

    expect(
      compiled.querySelector('a[routerLink="/app/send-package"]')
    ).not.toBeNull();

    expect(
      compiled.querySelector('a[routerLink="/app/shipments"]')
    ).toBeNull();

    expect(
      compiled.querySelector('.btn-logout')
    ).not.toBeNull();
  });

  it('should display staff navigation for a clerk', () => {
    // Arrange
    mockAuthService.hasRole.mockImplementation(
      (role: string): boolean => role === 'ROLE_CLERK'
    );

    // Act
    fixture.detectChanges();

    // Assert
    const compiled = fixture.nativeElement as HTMLElement;

    expect(
      compiled.querySelector('a[routerLink="/app/shipments"]')
    ).not.toBeNull();

    expect(
      compiled.querySelector('a[routerLink="/app/register-shipment"]')
    ).not.toBeNull();

    expect(
      compiled.querySelector('a[routerLink="/app/admin/user-management"]')
    ).toBeNull();
  });

  it('should display courier task navigation for a courier', () => {
    // Arrange
    mockAuthService.hasRole.mockImplementation(
      (role: string): boolean => role === 'ROLE_COURIER'
    );

    // Act
    fixture.detectChanges();

    // Assert
    const compiled = fixture.nativeElement as HTMLElement;

    expect(
      compiled.querySelector('a[routerLink="/app/my-tasks"]')
    ).not.toBeNull();

    expect(
      compiled.querySelector('a[routerLink="/app/admin/user-management"]')
    ).toBeNull();
  });

  it('should display administration navigation for an administrator', () => {
    // Arrange
    mockAuthService.hasRole.mockImplementation(
      (role: string): boolean => role === 'ROLE_ADMIN'
    );

    // Act
    fixture.detectChanges();

    // Assert
    const compiled = fixture.nativeElement as HTMLElement;

    expect(
      compiled.querySelector('a[routerLink="/app/shipments"]')
    ).not.toBeNull();

    expect(
      compiled.querySelector('a[routerLink="/app/register-shipment"]')
    ).not.toBeNull();

    expect(
      compiled.querySelector(
        'a[routerLink="/app/admin/user-management"]'
      )
    ).not.toBeNull();

    expect(
      compiled.querySelector('a[routerLink="/app/admin/company"]')
    ).not.toBeNull();

    expect(
      compiled.querySelector('a[routerLink="/app/admin/offices"]')
    ).not.toBeNull();

    expect(
      compiled.querySelector('a[routerLink="/app/admin/reports"]')
    ).not.toBeNull();
  });

  it('should call AuthService logout when the logout button is clicked', () => {
    // Arrange
    fixture.detectChanges();

    const logoutButton =
      fixture.nativeElement.querySelector(
        '.btn-logout'
      ) as HTMLButtonElement;

    // Act
    logoutButton.click();

    // Assert
    expect(mockAuthService.logout)
      .toHaveBeenCalledOnce();
  });
});
