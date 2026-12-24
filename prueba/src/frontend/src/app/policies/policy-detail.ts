import { CurrencyPipe, DatePipe } from '@angular/common';
import { Component, OnInit, inject, input, signal } from '@angular/core';
import { FormControl, FormGroup, ReactiveFormsModule } from '@angular/forms';
import { RouterLink } from '@angular/router';
import { forkJoin } from 'rxjs';
import { Api } from '../core/api';
import { Policy } from '../core/models';
import { ApiRequest } from '../core/request';
import { ErrorBox, Field, LabelPipe, Status } from '../shared/ui';

@Component({
  selector: 'app-policy-detail',
  imports: [CurrencyPipe, DatePipe, ReactiveFormsModule, RouterLink, ErrorBox, Field, LabelPipe, Status],
  template: `
    <app-error [error]="loading.error()" />
    @if (policy(); as p) {
      <div class="heading">
        <h1>{{ p.policyNumber }}: {{ p.businessName }}</h1>
        <app-status [value]="p.status" />
      </div>
      <dl class="card facts">
        <div class="main-fact"><dt>Premium in force today</dt><dd>{{ p.premiumInForce | currency: 'EUR' }}</dd></div>
        <div><dt>Insured value</dt><dd>{{ p.insuredValue | currency: 'EUR' }}</dd></div>
        <div><dt>Business type</dt><dd>{{ p.businessType | label }}</dd></div>
        <div><dt>Term</dt><dd>{{ p.startDate | date: 'd MMM y' }} to {{ p.endDate | date: 'd MMM y' }}</dd></div>
        @if (p.cancelledFrom) {<div><dt>Cancelled from</dt><dd>{{ p.cancelledFrom | date: 'd MMM y' }}</dd></div>}
        <div><dt>Issued from</dt><dd><a [routerLink]="['/quotes', p.quoteId]">Quote {{ p.quoteId }}</a></dd></div>
      </dl>

      <h2>Premium movements</h2>
      <div class="table-wrap">
        <table>
          <thead>
            <tr><th>Type</th><th>Effective</th><th class="num">Amount</th><th>Recorded by</th><th>Recorded at</th><th>Reason</th></tr>
          </thead>
          <tbody>
            @for (m of p.movements; track m.id) {
              <tr>
                <td>{{ m.type | label }}</td>
                <td>{{ m.effectiveDate | date: 'd MMM y' }}</td>
                <td class="num">{{ m.amount | currency: 'EUR' }}</td>
                <td>{{ m.recordedBy }}</td>
                <td>{{ m.recordedAt | date: 'd MMM y, HH:mm' }}</td>
                <td>{{ m.reason }}</td>
              </tr>
            }
          </tbody>
        </table>
      </div>

      <h2>Versions</h2>
      <div class="table-wrap">
        <table>
          <thead>
            <tr><th>Version</th><th>Effective</th><th class="num">Insured value</th><th class="num">Annual premium</th></tr>
          </thead>
          <tbody>
            @for (v of p.versions; track v.number) {
              <tr>
                <td>{{ v.number }}</td>
                <td>{{ v.effectiveDate | date: 'd MMM y' }}</td>
                <td class="num">{{ v.insuredValue | currency: 'EUR' }}</td>
                <td class="num">{{ v.annualPremium | currency: 'EUR' }}</td>
              </tr>
            }
          </tbody>
        </table>
      </div>

      @if (p.status === 'ACTIVE') {
        <div class="columns">
          <form class="card" [formGroup]="endorsement" (ngSubmit)="endorse(p)">
            <h2>Change the insured value</h2>
            <app-field label="New insured value (€)" name="insuredValue" [error]="endorsing.error()">
              <input type="number" step="0.01" formControlName="insuredValue" />
            </app-field>
            <app-field label="Effective date" name="effectiveDate" [error]="endorsing.error()">
              <input type="date" formControlName="effectiveDate" [min]="earliest()" [max]="p.endDate" />
            </app-field>
            <app-field label="Reason" name="reason" [error]="endorsing.error()">
              <textarea formControlName="reason" maxlength="300" rows="2"></textarea>
            </app-field>
            <app-error [error]="endorsing.error()" />
            <button class="primary" [disabled]="endorsing.busy() || cancelling.busy()">Save change</button>
          </form>

          <form class="card" [formGroup]="cancellation" (ngSubmit)="cancel(p)">
            <h2>Cancel the policy</h2>
            <p>The premium for the days remaining is refunded. This cannot be undone.</p>
            <app-field label="Effective date" name="effectiveDate" [error]="cancelling.error()">
              <input type="date" formControlName="effectiveDate" [min]="earliest()" [max]="p.endDate" />
            </app-field>
            <app-field label="Reason" name="reason" [error]="cancelling.error()">
              <textarea formControlName="reason" maxlength="300" rows="2"></textarea>
            </app-field>
            <app-error [error]="cancelling.error()" />
            <button class="danger" [disabled]="endorsing.busy() || cancelling.busy()">Cancel policy</button>
          </form>
        </div>
      }
    }
  `,
})
export class PolicyDetail implements OnInit {
  private readonly api = inject(Api);

  readonly policyNumber = input.required<string>();
  protected readonly loading = new ApiRequest();
  protected readonly endorsing = new ApiRequest();
  protected readonly cancelling = new ApiRequest();
  protected readonly policy = signal<Policy | null>(null);
  protected readonly earliest = signal('');
  private today = '';

  protected readonly endorsement = new FormGroup({
    insuredValue: new FormControl<number | null>(null),
    effectiveDate: new FormControl<string | null>(null),
    reason: new FormControl('', { nonNullable: true }),
  });
  protected readonly cancellation = new FormGroup({
    effectiveDate: new FormControl<string | null>(null),
    reason: new FormControl('', { nonNullable: true }),
  });

  ngOnInit(): void {
    const calls = { reference: this.api.reference(), policy: this.api.policy(this.policyNumber()) };
    this.loading.run(forkJoin(calls), ({ reference, policy }) => {
      this.today = reference.today;
      this.show(policy);
      this.cancellation.patchValue({ effectiveDate: this.earliest() });
    });
  }

  protected endorse(policy: Policy): void {
    const value = this.endorsement.getRawValue();
    this.endorsing.run(
      this.api.endorse(policy.policyNumber, { ...value, effectiveDate: value.effectiveDate || null }),
      (updated) => this.show(updated),
    );
  }

  protected cancel(policy: Policy): void {
    const value = this.cancellation.getRawValue();
    this.cancelling.run(
      this.api.cancel(policy.policyNumber, { ...value, effectiveDate: value.effectiveDate || null }),
      (updated) => this.show(updated),
    );
  }

  private show(policy: Policy): void {
    this.policy.set(policy);
    // Changes go in date order. ISO dates compare correctly as text; the last version is never before the start.
    const lastChange = policy.versions[policy.versions.length - 1].effectiveDate;
    this.earliest.set(lastChange > this.today ? lastChange : this.today);
    this.endorsement.reset({ effectiveDate: this.earliest() });
  }
}
