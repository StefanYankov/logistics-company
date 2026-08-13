import {HttpClient, provideHttpClient, withInterceptors} from '@angular/common/http';
import {HttpTestingController, provideHttpClientTesting} from '@angular/common/http/testing';
import {TestBed} from '@angular/core/testing';
import type {Mock} from 'vitest';

import {AuthService} from './auth.service';
import {authInterceptor} from './auth.interceptor';

interface AuthServiceMock {
  getToken: Mock<() => string | null>;
}

describe('authInterceptor', () => {
  let httpClient: HttpClient;
  let httpTestingController: HttpTestingController;
  let mockAuthService: AuthServiceMock;

  beforeEach(() => {
    // Arrange
    mockAuthService = { getToken: vi.fn() };

    TestBed.configureTestingModule({
      providers: [
        { provide: AuthService, useValue: mockAuthService },
        provideHttpClient(withInterceptors([authInterceptor])),
        provideHttpClientTesting()
      ]
    });

    httpClient = TestBed.inject(HttpClient);
    httpTestingController = TestBed.inject(HttpTestingController);
  });

  afterEach(() => {
    httpTestingController.verify();
  });

  it('should add the bearer token when a token exists', () => {
    // Arrange
    mockAuthService.getToken.mockReturnValue('mock-jwt-token');

    // Act
    httpClient.get('/api/test').subscribe();
    const request = httpTestingController.expectOne('/api/test');

    // Assert
    expect(request.request.headers.get('Authorization'))
      .toBe('Bearer mock-jwt-token');
    request.flush({});
  });

  it('should preserve existing headers when adding the bearer token', () => {
    // Arrange
    mockAuthService.getToken.mockReturnValue('mock-jwt-token');

    // Act
    httpClient.get('/api/test', {
      headers: { 'X-Correlation-ID': 'test-correlation-id' }
    }).subscribe();
    const request = httpTestingController.expectOne('/api/test');

    // Assert
    expect(request.request.headers.get('Authorization'))
      .toBe('Bearer mock-jwt-token');
    expect(request.request.headers.get('X-Correlation-ID'))
      .toBe('test-correlation-id');
    request.flush({});
  });

  it('should not add an authorization header when no token exists', () => {
    // Arrange
    mockAuthService.getToken.mockReturnValue(null);

    // Act
    httpClient.get('/api/test').subscribe();
    const request = httpTestingController.expectOne('/api/test');

    // Assert
    expect(request.request.headers.has('Authorization')).toBe(false);
    request.flush({});
  });
});
