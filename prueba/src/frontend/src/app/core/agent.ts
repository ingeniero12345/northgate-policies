import { HttpInterceptorFn } from '@angular/common/http';
import { Injectable, inject, signal } from '@angular/core';

const KEY = 'northgate.agent';

/** The declared agent. It is not a login: authentication is out of scope. */
@Injectable({ providedIn: 'root' })
export class AgentStore {
  private readonly current = signal(localStorage.getItem(KEY) ?? '');
  readonly name = this.current.asReadonly();

  set(name: string): void {
    this.current.set(name);
    localStorage.setItem(KEY, name);
  }
}

/** Percent-encoded because HTTP headers cannot carry every alphabet. */
export const agentInterceptor: HttpInterceptorFn = (request, next) => {
  const name = inject(AgentStore).name().trim();
  return next(name ? request.clone({ setHeaders: { 'X-Agent': encodeURIComponent(name) } }) : request);
};
