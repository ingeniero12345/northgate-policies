import { CurrencyPipe, DatePipe } from '@angular/common';
import { Component, OnInit, inject, input, signal } from '@angular/core';
import { FormControl, ReactiveFormsModule } from '@angular/forms';
import { Router, RouterLink } from '@angular/router';
import { Api } from '../core/api';
import { Quote } from '../core/models';
import { ApiRequest } from '../core/request';
import { ErrorBox, Field, LabelPipe, Status } from '../shared/ui';

@Component({
  selector: 'app-quote-detail',
  imports: [CurrencyPipe, DatePipe, ReactiveFormsModule, RouterLink, ErrorBox, Field, LabelPipe, Status],
  template: `
    <app-error [error]="loading.error()" />
    @if (quote(); as q) {
      <div class="heading">
        <h1>Quote {{ q.id }}: {{ q.businessName }}</h1>
        <app-status [value]="q.status" />
      </div>
      <dl class="card facts">
        <div class="main-fact"><dt>Annual premium</dt><dd>{{ q.annualPremium | currency: 'EUR' }}</dd></div>
        <div><dt>Business type</dt><dd>{{ q.businessType | label }}</dd></div>
        <div><dt>Insured value</dt><dd>{{ q.insuredValue | currency: 'EUR' }}</dd></div>
        <div><dt>Start date</dt><dd>{{ q.startDate | date: 'd MMM y' }}</dd></div>
        <div><dt>Valid until</dt><dd>{{ q.validUntil | date: 'd MMM y' }}</dd></div>
        <div><dt>Created by</dt><dd>{{ q.createdBy }}</dd></div>
        @if (q.reviewReason) {<div><dt>Why it needs review</dt><dd>{{ q.reviewReason }}</dd></div>}
        @if (q.reviewedBy) {
          <div>
            <dt>Reviewed by</dt>
            <dd>{{ q.reviewedBy }}, {{ q.reviewedAt | date: 'd MMM y, HH:mm' }}: {{ q.reviewComment }}</dd>
          </div>
        }
      </dl>

      @switch (q.status) {
        @case ('READY') {
          <app-error [error]="action.error()" />
          <button class="primary" type="button" [disabled]="action.busy()" (click)="issue(q)">Issue policy</button>
        }
        @case ('PENDING_REVIEW') {
          <form class="card" (submit)="$event.preventDefault()">
            <h2>Review</h2>
            <p>An agent other than {{ q.createdBy }} must decide. The decision is final.</p>
            <app-field label="Reason" name="reason" [error]="action.error()">
              <textarea [formControl]="reason" maxlength="300" rows="3"></textarea>
            </app-field>
            <app-error [error]="action.error()" />
            <div class="actions">
              <button class="primary" type="button" [disabled]="action.busy()" (click)="review(q, 'APPROVE')">Approve</button>
              <button class="danger" type="button" [disabled]="action.busy()" (click)="review(q, 'REJECT')">Reject</button>
            </div>
          </form>
        }
        @case ('ISSUED') {
          <p>Issued as policy <a [routerLink]="['/policies', q.policyNumber]">{{ q.policyNumber }}</a>.</p>
        }
        @default {
          <p>This quote can no longer be issued. <a routerLink="/quotes/new">Create a new quote</a>.</p>
        }
      }
    }
  `,
})
export class QuoteDetail implements OnInit {
  private readonly api = inject(Api);
  private readonly router = inject(Router);

  readonly id = input.required<string>();
  protected readonly loading = new ApiRequest();
  protected readonly action = new ApiRequest();
  protected readonly quote = signal<Quote | null>(null);
  protected readonly reason = new FormControl('', { nonNullable: true });

  ngOnInit(): void {
    this.loading.run(this.api.quote(this.id()), (quote) => this.quote.set(quote));
  }

  protected issue(quote: Quote): void {
    this.action.run(this.api.issue(quote.id), (policy) =>
      this.router.navigate(['/policies', policy.policyNumber]),
    );
  }

  protected review(quote: Quote, decision: 'APPROVE' | 'REJECT'): void {
    this.action.run(this.api.reviewQuote(quote.id, decision, this.reason.value), (updated) =>
      this.quote.set(updated),
    );
  }
}
