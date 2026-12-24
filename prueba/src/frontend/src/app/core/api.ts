import { HttpClient } from '@angular/common/http';
import { Injectable, inject } from '@angular/core';
import { Observable } from 'rxjs';
import { NewQuote, Page, Policy, PolicySummary, Quote, Reference } from './models';

@Injectable({ providedIn: 'root' })
export class Api {
  private readonly http = inject(HttpClient);

  reference(): Observable<Reference> {
    return this.http.get<Reference>('/api/reference');
  }

  createQuote(quote: NewQuote): Observable<Quote> {
    return this.http.post<Quote>('/api/quotes', quote);
  }

  quotes(status: string, page: number): Observable<Page<Quote>> {
    return this.http.get<Page<Quote>>('/api/quotes', { params: { page, ...(status && { status }) } });
  }

  quote(id: string): Observable<Quote> {
    return this.http.get<Quote>(`/api/quotes/${encodeURIComponent(id)}`);
  }

  reviewQuote(id: number, decision: 'APPROVE' | 'REJECT', reason: string): Observable<Quote> {
    return this.http.post<Quote>(`/api/quotes/${id}/review`, { decision, reason });
  }

  issue(quoteId: number): Observable<Policy> {
    return this.http.post<Policy>(`/api/quotes/${quoteId}/issue`, null);
  }

  policies(q: string, status: string, page: number): Observable<Page<PolicySummary>> {
    return this.http.get<Page<PolicySummary>>('/api/policies', {
      params: { page, ...(q && { q }), ...(status && { status }) },
    });
  }

  policy(policyNumber: string): Observable<Policy> {
    return this.http.get<Policy>(`/api/policies/${encodeURIComponent(policyNumber)}`);
  }

  endorse(
    policyNumber: string,
    change: { insuredValue: number | null; effectiveDate: string | null; reason: string },
  ): Observable<Policy> {
    return this.http.post<Policy>(`/api/policies/${policyNumber}/endorsements`, change);
  }

  cancel(
    policyNumber: string,
    change: { effectiveDate: string | null; reason: string },
  ): Observable<Policy> {
    return this.http.post<Policy>(`/api/policies/${policyNumber}/cancellation`, change);
  }
}
