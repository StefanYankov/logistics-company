import {CommonModule} from '@angular/common';
import {HttpErrorResponse} from '@angular/common/http';
import {Component, inject, signal} from '@angular/core';
import {FormBuilder, ReactiveFormsModule, Validators} from '@angular/forms';
import {Router, RouterLink} from '@angular/router';
import {finalize} from 'rxjs/operators';

import {LoginRequest, ProblemDetail} from '../../../api';
import {AuthService} from '../../../shared/auth.service';

/**
 * Handles user authentication and post-login navigation.
 */
@Component({
  selector: 'app-login',
  standalone: true,
  imports: [CommonModule, ReactiveFormsModule, RouterLink],
  templateUrl: './login.html',
  styleUrl: './login.css'
})
export class Login {
  private readonly authService = inject(AuthService);
  private readonly router = inject(Router);
  private readonly formBuilder = inject(FormBuilder);

  readonly errorMessage = signal<string | null>(null);
  readonly isLoading = signal(false);

  readonly loginForm = this.formBuilder.nonNullable.group({
    username: ['', Validators.required],
    password: ['', Validators.required]
  });
  /**
   * Validates and submits login credentials.
   */
  onSubmit(): void {
    if (this.isLoading()) {
      return;
    }

    if (this.loginForm.invalid) {
      this.loginForm.markAllAsTouched();
      return;
    }

    this.isLoading.set(true);
    this.errorMessage.set(null);

    const credentials: LoginRequest = this.loginForm.getRawValue();

    this.authService.login(credentials).pipe(
      finalize(() => this.isLoading.set(false))
    ).subscribe({
      next: () => {
        const role = this.authService.getDecodedToken()?.role;
        const destination = role === 'ROLE_CLIENT'
          ? ['/app/send-package']
          : ['/app/shipments'];

        void this.router.navigate(destination);
      },
      error: (error: HttpErrorResponse) => {
        const problem = this.readProblemDetail(error);

        if (error.status === 401) {
          this.errorMessage.set(
            problem?.detail || 'Invalid username or password.'
          );
          return;
        }

        if (error.status === 0 || error.status >= 500) {
          this.errorMessage.set(
            'The login service is currently unavailable. Please try again.'
          );
          return;
        }

        this.errorMessage.set(
          problem?.detail || 'Login failed. Please try again.'
        );
      }
    });
  }

  private readProblemDetail(error: HttpErrorResponse): ProblemDetail | null {
    if (
      typeof error.error === 'object'
      && error.error !== null
    ) {
      return error.error as ProblemDetail;
    }

    return null;
  }
}
