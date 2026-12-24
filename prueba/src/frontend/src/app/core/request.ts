import { signal } from '@angular/core';
import { Observable } from 'rxjs';
import { ApiError, toApiError } from './api-error';

/** Runs one API call at a time and keeps its progress and failure for the template. */
export class ApiRequest {
  readonly busy = signal(false);
  readonly error = signal<ApiError | null>(null);

  run<T>(call: Observable<T>, onSuccess: (result: T) => void): void {
    if (this.busy()) {
      return;
    }
    this.busy.set(true);
    this.error.set(null);
    call.subscribe({
      next: (result) => {
        this.busy.set(false);
        onSuccess(result);
      },
      error: (failure) => {
        this.busy.set(false);
        this.error.set(toApiError(failure));
      },
    });
  }
}
