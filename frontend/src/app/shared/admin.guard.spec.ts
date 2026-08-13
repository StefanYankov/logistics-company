import {TestBed} from '@angular/core/testing';
import {ActivatedRouteSnapshot, Router, RouterStateSnapshot, UrlTree} from '@angular/router';
import type {Mock} from 'vitest';

import {adminGuard} from './admin.guard';
import {AuthService} from './auth.service';

interface AuthServiceMock {
  isLoggedIn: Mock<() => boolean>;
  hasRole: Mock<(role: string) => boolean>;
}

interface RouterMock {
  parseUrl: Mock<(url: string) => UrlTree>;
}

describe('adminGuard', () => {
  let mockAuthService: AuthServiceMock;
  let mockRouter: RouterMock;
  let redirectUrlTree: UrlTree;

  const route = {} as ActivatedRouteSnapshot;
  const state = {
    url: '/app/admin'
  } as RouterStateSnapshot;

  beforeEach(() => {
    // Arrange
    redirectUrlTree = {} as UrlTree;

    mockAuthService = {
      isLoggedIn: vi.fn(),
      hasRole: vi.fn()
    };

    mockRouter = {
      parseUrl: vi.fn().mockReturnValue(redirectUrlTree)
    };

    TestBed.configureTestingModule({
      providers: [
        {
          provide: AuthService,
          useValue: mockAuthService
        },
        {
          provide: Router,
          useValue: mockRouter
        }
      ]
    });
  });

  it('should allow an authenticated administrator', () => {
    // Arrange
    mockAuthService.isLoggedIn.mockReturnValue(true);
    mockAuthService.hasRole.mockReturnValue(true);

    // Act
    const result = runGuard();

    // Assert
    expect(result).toBe(true);

    expect(mockAuthService.isLoggedIn)
      .toHaveBeenCalledOnce();

    expect(mockAuthService.hasRole)
      .toHaveBeenCalledOnce();

    expect(mockAuthService.hasRole)
      .toHaveBeenCalledWith('ROLE_ADMIN');

    expect(mockRouter.parseUrl)
      .not.toHaveBeenCalled();
  });

  it('should redirect an authenticated non-administrator to /app', () => {
    // Arrange
    mockAuthService.isLoggedIn.mockReturnValue(true);
    mockAuthService.hasRole.mockReturnValue(false);

    // Act
    const result = runGuard();

    // Assert
    expect(result).toBe(redirectUrlTree);

    expect(mockAuthService.isLoggedIn)
      .toHaveBeenCalledOnce();

    expect(mockAuthService.hasRole)
      .toHaveBeenCalledWith('ROLE_ADMIN');

    expect(mockRouter.parseUrl)
      .toHaveBeenCalledWith('/app');
  });

  it('should redirect an unauthenticated user to /app', () => {
    // Arrange
    mockAuthService.isLoggedIn.mockReturnValue(false);

    // Act
    const result = runGuard();

    // Assert
    expect(result).toBe(redirectUrlTree);

    expect(mockAuthService.isLoggedIn)
      .toHaveBeenCalledOnce();

    expect(mockAuthService.hasRole)
      .not.toHaveBeenCalled();

    expect(mockRouter.parseUrl)
      .toHaveBeenCalledWith('/app');
  });

  function runGuard(): boolean | UrlTree {
    return TestBed.runInInjectionContext(
      () => adminGuard(route, state)
    ) as boolean | UrlTree;
  }
});
