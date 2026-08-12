import {ComponentFixture, TestBed} from '@angular/core/testing';
import {provideRouter, Router} from '@angular/router';

import {AuthService, DecodedToken} from '../../../shared/auth.service';
import {Home} from './home';

interface AuthServiceMock {
  isLoggedIn: ReturnType<typeof vi.fn>;
  getDecodedToken: ReturnType<typeof vi.fn>;
}

describe('Home', () => {
  let component: Home;
  let fixture: ComponentFixture<Home>;
  let mockAuthService: AuthServiceMock;
  let router: Router;

  beforeEach(async () => {
    // Arrange
    mockAuthService = {
      isLoggedIn: vi.fn().mockReturnValue(false),
      getDecodedToken: vi.fn()
    };

    await TestBed.configureTestingModule({
      imports: [Home],
      providers: [
        provideRouter([]),
        {
          provide: AuthService,
          useValue: mockAuthService
        }
      ]
    }).compileComponents();

    fixture = TestBed.createComponent(Home);
    component = fixture.componentInstance;
    router = TestBed.inject(Router);

    vi.spyOn(router, 'navigate')
      .mockResolvedValue(true);
  });

  it('should create', () => {
    // Act and Assert
    expect(component).toBeTruthy();
  });

  it('should redirect an authenticated client to the client dashboard', () => {
    // Arrange
    mockAuthService.isLoggedIn.mockReturnValue(true);
    mockAuthService.getDecodedToken.mockReturnValue(
      createDecodedToken('ROLE_CLIENT')
    );

    // Act
    fixture.detectChanges();

    // Assert
    expect(router.navigate)
      .toHaveBeenCalledWith(['/app']);
  });

  it('should redirect an authenticated clerk to the shipment list', () => {
    // Arrange
    mockAuthService.isLoggedIn.mockReturnValue(true);
    mockAuthService.getDecodedToken.mockReturnValue(
      createDecodedToken('ROLE_CLERK')
    );

    // Act
    fixture.detectChanges();

    // Assert
    expect(router.navigate)
      .toHaveBeenCalledWith(['/app/shipments']);
  });

  it('should redirect an authenticated courier to the shipment list', () => {
    // Arrange
    mockAuthService.isLoggedIn.mockReturnValue(true);
    mockAuthService.getDecodedToken.mockReturnValue(
      createDecodedToken('ROLE_COURIER')
    );

    // Act
    fixture.detectChanges();

    // Assert
    expect(router.navigate)
      .toHaveBeenCalledWith(['/app/shipments']);
  });

  it('should redirect an authenticated administrator to the shipment list', () => {
    // Arrange
    mockAuthService.isLoggedIn.mockReturnValue(true);
    mockAuthService.getDecodedToken.mockReturnValue(
      createDecodedToken('ROLE_ADMIN')
    );

    // Act
    fixture.detectChanges();

    // Assert
    expect(router.navigate)
      .toHaveBeenCalledWith(['/app/shipments']);
  });

  it('should remain on the public home page when unauthenticated', () => {
    // Arrange
    mockAuthService.isLoggedIn.mockReturnValue(false);

    // Act
    fixture.detectChanges();

    // Assert
    expect(router.navigate)
      .not.toHaveBeenCalled();

    expect(mockAuthService.getDecodedToken)
      .not.toHaveBeenCalled();
  });

  it('should remain on the public home page when the token cannot be decoded', () => {
    // Arrange
    mockAuthService.isLoggedIn.mockReturnValue(true);
    mockAuthService.getDecodedToken.mockReturnValue(null);

    // Act
    fixture.detectChanges();

    // Assert
    expect(router.navigate)
      .not.toHaveBeenCalled();
  });

  it('should navigate to public tracking when a tracking number is submitted', () => {
    // Arrange
    fixture.detectChanges();

    const trackingInput =
      fixture.nativeElement.querySelector(
        'input'
      ) as HTMLInputElement;

    trackingInput.value = '  TRK-12345  ';

    // Act
    component.onTrackSubmit();

    // Assert
    expect(router.navigate)
      .toHaveBeenCalledWith([
        '/track',
        'TRK-12345'
      ]);
  });

  it('should not navigate when the tracking number is blank', () => {
    // Arrange
    fixture.detectChanges();

    const trackingInput =
      fixture.nativeElement.querySelector(
        'input'
      ) as HTMLInputElement;

    trackingInput.value = '   ';

    // Act
    component.onTrackSubmit();

    // Assert
    expect(router.navigate)
      .not.toHaveBeenCalled();
  });

  function createDecodedToken(role: string): DecodedToken {
    return {
      sub: 'test-user',
      userId: '00000000-0000-0000-0000-000000000001',
      role,
      iat: 1,
      exp: 2
    };
  }
});
