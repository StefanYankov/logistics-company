import {provideHttpClient} from '@angular/common/http';
import {HttpTestingController, provideHttpClientTesting} from '@angular/common/http/testing';
import {TestBed} from '@angular/core/testing';
import {Router} from '@angular/router';

import {AuthService} from './auth.service';

class InMemoryStorage implements Storage {
  private readonly values = new Map<string, string>();

  get length(): number {
    return this.values.size;
  }

  clear(): void {
    this.values.clear();
  }

  getItem(key: string): string | null {
    return this.values.get(key) ?? null;
  }

  key(index: number): string | null {
    return Array.from(this.values.keys())[index] ?? null;
  }

  removeItem(key: string): void {
    this.values.delete(key);
  }

  setItem(key: string, value: string): void {
    this.values.set(key, String(value));
  }
}

describe('AuthService', () => {
  let service: AuthService;
  let httpMock: HttpTestingController;
  let mockRouter: {
    navigate: ReturnType<typeof vi.fn>;
  };

  beforeEach(() => {
    // Arrange
    vi.stubGlobal('localStorage', new InMemoryStorage());

    mockRouter = {
      navigate: vi.fn()
    };

    TestBed.configureTestingModule({
      providers: [
        AuthService,
        provideHttpClient(),
        provideHttpClientTesting(),
        {
          provide: Router,
          useValue: mockRouter
        }
      ]
    });

    service = TestBed.inject(AuthService);
    httpMock = TestBed.inject(HttpTestingController);

    localStorage.clear();
  });

  afterEach(() => {
    httpMock.verify();
    localStorage.clear();
    vi.unstubAllGlobals();
  });

  it('should be created', () => {
    // Act and Assert
    expect(service).toBeTruthy();
  });

  it('should store JWT on successful login', () => {
    // Arrange
    const credentials = {
      username: 'admin',
      password: 'password'
    };

    const response = {
      token: 'mock-jwt-token'
    };

    // Act
    service.login(credentials).subscribe();

    const request = httpMock.expectOne('/api/auth/login');

    request.flush(response);

    // Assert
    expect(request.request.method).toBe('POST');

    expect(request.request.body).toEqual(credentials);

    expect(localStorage.getItem('logistics_jwt'))
      .toBe('mock-jwt-token');
  });

  it('should not store a token when the response has no token', () => {
    // Arrange
    const credentials = {
      username: 'admin',
      password: 'password'
    };

    // Act
    service.login(credentials).subscribe();

    const request = httpMock.expectOne('/api/auth/login');

    request.flush({});

    // Assert
    expect(localStorage.getItem('logistics_jwt')).toBeNull();
  });

  it('should clear JWT and navigate to login on logout', () => {
    // Arrange
    localStorage.setItem(
      'logistics_jwt',
      'existing-token'
    );

    // Act
    service.logout();

    // Assert
    expect(localStorage.getItem('logistics_jwt')).toBeNull();

    expect(mockRouter.navigate)
      .toHaveBeenCalledWith(['/login']);
  });

  it('should return true for isLoggedIn when token exists', () => {
    // Arrange
    localStorage.setItem(
      'logistics_jwt',
      'some-token'
    );

    // Act
    const result = service.isLoggedIn();

    // Assert
    expect(result).toBe(true);
  });

  it('should return false for isLoggedIn when token does not exist', () => {
    // Act
    const result = service.isLoggedIn();

    // Assert
    expect(result).toBe(false);
  });
});
