import { CurrencyPipe, DatePipe } from '@angular/common';
import { Component, computed, inject, input } from '@angular/core';
import { Router, RouterLink } from '@angular/router';
import { Api } from '../core/api';
import { QuoteStatus } from '../core/models';
import { pageNumber, pagedList } from '../shared/paged-list';
import { ErrorBox, LabelPipe, Pager, Status } from '../shared/ui';

@Component({
  selector: 'app-quote-list',
  imports: [CurrencyPipe, DatePipe, RouterLink, ErrorBox, LabelPipe, Pager, Status],
  template: `
    <div class="heading">
      <h1>Quotes</h1>
      <a class="button primary" routerLink="/quotes/new">New quote</a>
    </div>
    <div class="filters">
      <label>
        <span>Status</span>
        <select [value]="status() ?? ''" (change)="show($any($event.target).value, 0)">
          <option value="">All</option>
          @for (s of statuses; track s) {<option [value]="s" [selected]="s === status()">{{ s | label }}</option>}
        </select>
      </label>
    </div>
    <app-error [error]="list.error()" />
    @if (list.result(); as result) {
      <div class="table-wrap">
        <table>
          <thead>
            <tr>
              <th>Quote</th><th>Business</th><th>Type</th><th class="num">Insured value</th>
              <th class="num">Annual premium</th><th>Valid until</th><th>Status</th>
            </tr>
          </thead>
          <tbody>
            @for (quote of result.items; track quote.id) {
              <tr>
                <td><a [routerLink]="['/quotes', quote.id]">{{ quote.id }}</a></td>
                <td>{{ quote.businessName }}</td>
                <td>{{ quote.businessType | label }}</td>
                <td class="num">{{ quote.insuredValue | currency: 'EUR' }}</td>
                <td class="num">{{ quote.annualPremium | currency: 'EUR' }}</td>
                <td>{{ quote.validUntil | date: 'd MMM y' }}</td>
                <td><app-status [value]="quote.status" /></td>
              </tr>
            } @empty {
              <tr><td colspan="7">No quotes with this status.</td></tr>
            }
          </tbody>
        </table>
      </div>
      <app-pager [page]="result.page" [size]="result.size" [total]="result.total"
                 (go)="show(status() ?? '', $event)" />
    }
  `,
})
export class QuoteList {
  private readonly api = inject(Api);
  private readonly router = inject(Router);

  // Bound to the query string, so the browser's Back button keeps the filter.
  readonly status = input<string>();
  readonly page = input<string>();

  protected readonly statuses: QuoteStatus[] = ['PENDING_REVIEW', 'READY', 'ISSUED', 'REJECTED', 'EXPIRED'];
  protected readonly list = pagedList(
    computed(() => ({ status: this.status() ?? '', page: pageNumber(this.page()) })),
    (query) => this.api.quotes(query.status, query.page),
  );

  protected show(status: string, page: number): void {
    this.router.navigate(['/quotes'], { queryParams: { status: status || null, page: page || null } });
  }
}
