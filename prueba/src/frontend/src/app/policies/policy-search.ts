import { DatePipe } from '@angular/common';
import { Component, computed, inject, input } from '@angular/core';
import { Router, RouterLink } from '@angular/router';
import { Api } from '../core/api';
import { PolicyStatus } from '../core/models';
import { pageNumber, pagedList } from '../shared/paged-list';
import { ErrorBox, LabelPipe, Pager, Status } from '../shared/ui';

@Component({
  selector: 'app-policy-search',
  imports: [DatePipe, RouterLink, ErrorBox, LabelPipe, Pager, Status],
  template: `
    <div class="heading">
      <h1>Policies</h1>
      <a class="button primary" routerLink="/quotes/new">New quote</a>
    </div>
    <form class="filters" (submit)="$event.preventDefault(); show(text.value, statusBox.value, 0)">
      <label>
        <span>Policy number or business name</span>
        <input #text type="search" [value]="q() ?? ''" />
      </label>
      <label>
        <span>Status</span>
        <select #statusBox (change)="show(text.value, statusBox.value, 0)">
          <option value="">All</option>
          @for (s of statuses; track s) {<option [value]="s" [selected]="s === status()">{{ s | label }}</option>}
        </select>
      </label>
      <button>Search</button>
    </form>
    <app-error [error]="list.error()" />
    @if (list.result(); as result) {
      <div class="table-wrap">
        <table>
          <thead>
            <tr><th>Policy</th><th>Business</th><th>Type</th><th>Start</th><th>End</th><th>Status</th></tr>
          </thead>
          <tbody>
            @for (policy of result.items; track policy.policyNumber) {
              <tr>
                <td><a [routerLink]="['/policies', policy.policyNumber]">{{ policy.policyNumber }}</a></td>
                <td>{{ policy.businessName }}</td>
                <td>{{ policy.businessType | label }}</td>
                <td>{{ policy.startDate | date: 'd MMM y' }}</td>
                <td>{{ policy.endDate | date: 'd MMM y' }}</td>
                <td><app-status [value]="policy.status" /></td>
              </tr>
            } @empty {
              <tr><td colspan="6">No policies found.</td></tr>
            }
          </tbody>
        </table>
      </div>
      <app-pager [page]="result.page" [size]="result.size" [total]="result.total"
                 (go)="show(q() ?? '', status() ?? '', $event)" />
    }
  `,
})
export class PolicySearch {
  private readonly api = inject(Api);
  private readonly router = inject(Router);

  // Bound to the query string, so the browser's Back button keeps the search.
  readonly q = input<string>();
  readonly status = input<string>();
  readonly page = input<string>();

  protected readonly statuses: PolicyStatus[] = ['ACTIVE', 'CANCELLED', 'EXPIRED'];
  protected readonly list = pagedList(
    computed(() => ({ q: this.q() ?? '', status: this.status() ?? '', page: pageNumber(this.page()) })),
    (query) => this.api.policies(query.q, query.status, query.page),
  );

  protected show(q: string, status: string, page: number): void {
    this.router.navigate(['/policies'], {
      queryParams: { q: q.trim() || null, status: status || null, page: page || null },
    });
  }
}
