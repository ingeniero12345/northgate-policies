import { CurrencyPipe } from '@angular/common';
import { Component, computed, inject, signal } from '@angular/core';
import { toSignal } from '@angular/core/rxjs-interop';
import { FormControl, FormGroup, ReactiveFormsModule } from '@angular/forms';
import { Router } from '@angular/router';
import { Api } from '../core/api';
import { BusinessType, Reference } from '../core/models';
import { ApiRequest } from '../core/request';
import { ErrorBox, Field } from '../shared/ui';

@Component({
  selector: 'app-quote-form',
  imports: [ReactiveFormsModule, CurrencyPipe, ErrorBox, Field],
  template: `
    <h1>New quote</h1>
    <app-error [error]="loading.error()" />
    @if (reference(); as ref) {
      <form class="card" [formGroup]="form" (ngSubmit)="submit()">
        <app-field label="Business name" name="businessName" [error]="saving.error()">
          <input formControlName="businessName" maxlength="120" />
        </app-field>
        <app-field label="Business type" name="businessType" [error]="saving.error()">
          <select formControlName="businessType">
            <option [ngValue]="null">Choose one</option>
            @for (type of ref.businessTypes; track type.code) {
              <option [ngValue]="type.code">{{ type.label }}</option>
            }
          </select>
        </app-field>
        <app-field label="Insured value (€)" name="insuredValue" [error]="saving.error()">
          <input type="number" step="0.01" formControlName="insuredValue" />
        </app-field>
        <app-field label="Start date" name="startDate" [error]="saving.error()">
          <input type="date" formControlName="startDate" [min]="ref.today" [max]="ref.maxStartDate" />
        </app-field>
        @if (needsReview()) {
          <p class="notice">
            Above the review limit for this business type: another agent will have to approve the quote
            before it can be issued.
          </p>
        }
        <app-error [error]="saving.error()" />
        <button class="primary" [disabled]="saving.busy()">Create quote</button>
      </form>

      <h2>Rates and review limits</h2>
      <div class="table-wrap">
        <table>
          <thead>
            <tr><th>Business type</th><th class="num">Rate per 1,000</th><th class="num">Review needed above</th></tr>
          </thead>
          <tbody>
            @for (type of ref.businessTypes; track type.code) {
              <tr>
                <td>{{ type.label }}</td>
                <td class="num">{{ type.rate | currency: 'EUR' }}</td>
                <td class="num">{{ type.reviewLimit | currency: 'EUR' }}</td>
              </tr>
            }
          </tbody>
        </table>
      </div>
    }
  `,
})
export class QuoteForm {
  private readonly api = inject(Api);
  private readonly router = inject(Router);

  protected readonly loading = new ApiRequest();
  protected readonly saving = new ApiRequest();
  protected readonly reference = signal<Reference | null>(null);
  protected readonly form = new FormGroup({
    businessName: new FormControl('', { nonNullable: true }),
    businessType: new FormControl<BusinessType | null>(null),
    insuredValue: new FormControl<number | null>(null),
    startDate: new FormControl<string | null>(null),
  });

  private readonly value = toSignal(this.form.valueChanges);
  protected readonly needsReview = computed(() => {
    const value = this.value();
    const type = this.reference()?.businessTypes.find((t) => t.code === value?.businessType);
    return !!type && (value?.insuredValue ?? 0) > type.reviewLimit;
  });

  constructor() {
    this.loading.run(this.api.reference(), (reference) => {
      this.reference.set(reference);
      this.form.patchValue({ startDate: reference.today });
    });
  }

  protected submit(): void {
    const value = this.form.getRawValue();
    this.saving.run(
      this.api.createQuote({ ...value, startDate: value.startDate || null }),
      (quote) => this.router.navigate(['/quotes', quote.id]),
    );
  }
}
