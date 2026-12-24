import { Signal, signal } from '@angular/core';
import { takeUntilDestroyed, toObservable } from '@angular/core/rxjs-interop';
import { EMPTY, Observable, catchError, switchMap } from 'rxjs';
import { ApiError, toApiError } from '../core/api-error';
import { Page } from '../core/models';

/** Loads a page each time the query changes; a slow older answer never replaces a newer one. */
export function pagedList<Q, T>(query: Signal<Q>, load: (query: Q) => Observable<Page<T>>) {
  const result = signal<Page<T> | null>(null);
  const error = signal<ApiError | null>(null);
  toObservable(query)
    .pipe(
      switchMap((q) =>
        load(q).pipe(
          catchError((failure) => {
            result.set(null);
            error.set(toApiError(failure));
            return EMPTY;
          }),
        ),
      ),
      takeUntilDestroyed(),
    )
    .subscribe((page) => {
      error.set(null);
      result.set(page);
    });
  return { result: result.asReadonly(), error: error.asReadonly() };
}

/** Page number from the URL; anything invalid is the first page. */
export function pageNumber(value: string | undefined): number {
  const page = Number(value);
  return Number.isInteger(page) && page > 0 ? page : 0;
}
