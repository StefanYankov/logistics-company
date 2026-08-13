import {HttpErrorResponse} from '@angular/common/http';
import {ComponentFixture, TestBed} from '@angular/core/testing';
import {provideRouter, Router} from '@angular/router';
import {Observable, of, Subject, throwError} from 'rxjs';
import type {Mock} from 'vitest';

import {LoginRequest, LoginResponse} from '../../../api';
import {AuthService, DecodedToken} from '../../../shared/auth.service';
import {Login} from './login';

type LoginFn = (credentials: LoginRequest) => Observable<LoginResponse>;
type GetDecodedTokenFn = () => DecodedToken | null;

interface AuthServiceMock {
  login: Mock<LoginFn>;
  getDecodedToken: Mock<GetDecodedTokenFn>;
}

describe('Login', () => {
  let component: Login;
  let fixture: ComponentFixture<Login>;
  let router: Router;
  let mockAuthService: AuthServiceMock;

  beforeEach(async () => {
    mockAuthService = {
      login: vi.fn(),
      getDecodedToken: vi.fn()
    };

    await TestBed.configureTestingModule({
      imports: [Login],
      providers: [
        provideRouter([
          {path: 'app/send-package', children: []},
          {path: 'app/shipments', children: []},
          {path: 'register', children: []}
        ]),
        {provide: AuthService, useValue: mockAuthService}
      ]
    }).compileComponents();

    fixture = TestBed.createComponent(Login);
    component = fixture.componentInstance;
    router = TestBed.inject(Router);
    vi.spyOn(router, 'navigate').mockResolvedValue(true);

    fixture.detectChanges();
    await fixture.whenStable();
  });

  it('should create with an invalid empty form', () => {
    expect(component).toBeTruthy();
    expect(component.loginForm.invalid).toBe(true);
    expect(component.isLoading()).toBe(false);
    expect(component.errorMessage()).toBeNull();
  });

  it('should submit the exact credentials', () => {
    fillValidForm();
    mockAuthService.login.mockReturnValue(of({token: 'jwt'}));
    mockAuthService.getDecodedToken.mockReturnValue(createToken('ROLE_ADMIN'));

    component.onSubmit();

    expect(mockAuthService.login).toHaveBeenCalledOnce();
    expect(mockAuthService.login).toHaveBeenCalledWith({
      username: 'admin',
      password: 'password123'
    });
  });

  it('should navigate a client to the send-package page', () => {
    fillValidForm();
    mockAuthService.login.mockReturnValue(of({token: 'jwt'}));
    mockAuthService.getDecodedToken.mockReturnValue(createToken('ROLE_CLIENT'));

    component.onSubmit();

    expect(router.navigate).toHaveBeenCalledWith(['/app/send-package']);
    expect(component.isLoading()).toBe(false);
  });

  it.each(['ROLE_ADMIN', 'ROLE_CLERK', 'ROLE_COURIER'])(
    'should navigate %s to the shipment page',
    role => {
      fillValidForm();
      mockAuthService.login.mockReturnValue(of({token: 'jwt'}));
      mockAuthService.getDecodedToken.mockReturnValue(createToken(role));

      component.onSubmit();

      expect(router.navigate).toHaveBeenCalledWith(['/app/shipments']);
      expect(component.isLoading()).toBe(false);
    }
  );

  it('should use the shipment page when the decoded token is unavailable', () => {
    fillValidForm();
    mockAuthService.login.mockReturnValue(of({token: 'jwt'}));
    mockAuthService.getDecodedToken.mockReturnValue(null);

    component.onSubmit();

    expect(router.navigate).toHaveBeenCalledWith(['/app/shipments']);
    expect(component.isLoading()).toBe(false);
  });

  it('should recover the rendered form after an asynchronous 401 response', async () => {
    const loginResponse = new Subject<LoginResponse>();
    fillValidForm();
    mockAuthService.login.mockReturnValue(loginResponse);

    component.onSubmit();
    await fixture.whenStable();
    expectSubmitButton('Logging in...', true);

    loginResponse.error(createHttpError(401, 'Bad credentials'));
    await fixture.whenStable();

    expect(component.isLoading()).toBe(false);
    expect(component.errorMessage()).toBe('Bad credentials');
    expectRenderedError('Bad credentials');
    expectSubmitButton('Sign In', false);
    expect(router.navigate).not.toHaveBeenCalled();
  });

  it('should use a safe 401 fallback when the response has no detail', async () => {
    fillValidForm();
    mockAuthService.login.mockReturnValue(
      throwError(() => createHttpError(401))
    );

    component.onSubmit();
    await fixture.whenStable();

    expect(component.errorMessage()).toBe('Invalid username or password.');
    expect(component.isLoading()).toBe(false);
  });

  it('should recover and offer retry after an asynchronous server error', async () => {
    const loginResponse = new Subject<LoginResponse>();
    fillValidForm();
    mockAuthService.login.mockReturnValue(loginResponse);

    component.onSubmit();
    loginResponse.error(createHttpError(500, 'Internal Server Error'));
    await fixture.whenStable();

    expect(component.errorMessage()).toBe(
      'The login service is currently unavailable. Please try again.'
    );
    expectRenderedError('The login service is currently unavailable. Please try again.');
    expectSubmitButton('Sign In', false);
  });

  it('should recover and offer retry after a network failure', async () => {
    fillValidForm();
    mockAuthService.login.mockReturnValue(
      throwError(() => createHttpError(0))
    );

    component.onSubmit();
    await fixture.whenStable();

    expect(component.errorMessage()).toBe(
      'The login service is currently unavailable. Please try again.'
    );
    expect(component.isLoading()).toBe(false);
  });

  it('should display backend detail for another client error', async () => {
    fillValidForm();
    mockAuthService.login.mockReturnValue(
      throwError(() => createHttpError(400, 'Invalid request'))
    );

    component.onSubmit();
    await fixture.whenStable();

    expect(component.errorMessage()).toBe('Invalid request');
    expect(component.isLoading()).toBe(false);
  });

  it('should mark controls as touched and skip the API for an invalid form', () => {
    component.onSubmit();

    expect(component.loginForm.controls.username.touched).toBe(true);
    expect(component.loginForm.controls.password.touched).toBe(true);
    expect(mockAuthService.login).not.toHaveBeenCalled();
  });

  it('should clear a previous error when retrying', () => {
    const pendingLogin = new Subject<LoginResponse>();
    fillValidForm();
    component.errorMessage.set('Previous error');
    mockAuthService.login.mockReturnValue(pendingLogin);

    component.onSubmit();

    expect(component.errorMessage()).toBeNull();
    expect(component.isLoading()).toBe(true);
    pendingLogin.complete();
  });

  it('should ignore repeated submissions while login is pending', () => {
    const pendingLogin = new Subject<LoginResponse>();
    fillValidForm();
    mockAuthService.login.mockReturnValue(pendingLogin);

    component.onSubmit();
    component.onSubmit();

    expect(mockAuthService.login).toHaveBeenCalledOnce();
    pendingLogin.complete();
  });

  function fillValidForm(): void {
    component.loginForm.setValue({
      username: 'admin',
      password: 'password123'
    });
  }

  function createToken(role: string): DecodedToken {
    return {
      sub: 'admin',
      userId: 'user-id',
      role,
      iat: 1,
      exp: 2
    };
  }

  function createHttpError(status: number, detail?: string): HttpErrorResponse {
    return new HttpErrorResponse({
      status,
      error: detail
        ? {detail, status, title: status === 401 ? 'Unauthorized' : 'Error'}
        : {},
      url: '/api/auth/login'
    });
  }

  function expectRenderedError(message: string): void {
    const element = fixture.nativeElement as HTMLElement;
    expect(element.querySelector('.server-error')?.textContent)
      .toContain(message);
  }

  function expectSubmitButton(text: string, disabled: boolean): void {
    const element = fixture.nativeElement as HTMLElement;
    const button = element.querySelector<HTMLButtonElement>('button[type="submit"]');
    expect(button?.textContent).toContain(text);
    expect(button?.disabled).toBe(disabled);
  }
});
