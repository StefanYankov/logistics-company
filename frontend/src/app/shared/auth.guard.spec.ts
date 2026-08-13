import {TestBed} from '@angular/core/testing';
import {ActivatedRouteSnapshot, Router, RouterStateSnapshot, UrlTree} from '@angular/router';
import type {Mock} from 'vitest';

import {authGuard} from './auth.guard';
import {AuthService} from './auth.service';

interface AuthServiceMock {
  isLoggedIn: Mock<() => boolean>;
}

interface RouterMock {
  createUrlTree: Mock<(commands: string[]) => UrlTree>;
}

describe('authGuard', () => {
  let mockAuthService: AuthServiceMock;
  let mockRouter: RouterMock;
  let loginUrlTree: UrlTree;

  const route = {} as ActivatedRouteSnapshot;
  const state = { url: '/app' } as RouterStateSnapshot;

  beforeEach(() => {
    // Arrange
    loginUrlTree = {} as UrlTree;
    mockAuthService = { isLoggedIn: vi.fn() };
    mockRouter = {
      createUrlTree: vi.fn().mockReturnValue(loginUrlTree)
    };

    TestBed.configureTestingModule({
      providers: [
        { provide: AuthService, useValue: mockAuthService },
        { provide: Router, useValue: mockRouter }
      ]
    });
  });

  it('should allow an authenticated user', () => {
    // Arrange
    mockAuthService.isLoggedIn.mockReturnValue(true);

    // Act
    const result = runGuard();

    // Assert
    expect(result).toBe(true);
    expect(mockAuthService.isLoggedIn).toHaveBeenCalledOnce();
    expect(mockRouter.createUrlTree).not.toHaveBeenCalled();
  });

  it('should redirect an unauthenticated user to /login', () => {
    // Arrange
    mockAuthService.isLoggedIn.mockReturnValue(false);

    // Act
    const result = runGuard();

    // Assert
    expect(result).toBe(loginUrlTree);
    expect(mockAuthService.isLoggedIn).toHaveBeenCalledOnce();
    expect(mockRouter.createUrlTree).toHaveBeenCalledWith(['/login']);
  });

  function runGuard(): boolean | UrlTree {
    return TestBed.runInInjectionContext(
      () => authGuard(route, state)
    ) as boolean | UrlTree;
  }
});
