import { Component, Pipe, PipeTransform, computed, input, output } from '@angular/core';
import { ApiError } from '../core/api-error';

/** RETAIL_SHOP -> Retail shop */
@Pipe({ name: 'label' })
export class LabelPipe implements PipeTransform {
  transform(code: string): string {
    const text = code.toLowerCase().replaceAll('_', ' ');
    return text.charAt(0).toUpperCase() + text.slice(1);
  }
}

@Component({
  selector: 'app-error',
  template: `@if (error(); as e) {<p class="error-box" role="alert">{{ e.message }}</p>}`,
})
export class ErrorBox {
  readonly error = input.required<ApiError | null>();
}

@Component({
  selector: 'app-field',
  template: `
    <label>
      <span>{{ label() }}</span>
      <ng-content />
    </label>
    @if (message(); as m) {<p class="field-error" role="alert">{{ label() }} {{ m }}</p>}
  `,
})
export class Field {
  readonly label = input.required<string>();
  /** Name of the field in the API contract. */
  readonly name = input.required<string>();
  readonly error = input.required<ApiError | null>();
  protected readonly message = computed(() => this.error()?.fields[this.name()]);
}

@Component({
  selector: 'app-status',
  imports: [LabelPipe],
  template: `<span class="status" [class]="value().toLowerCase()">{{ value() | label }}</span>`,
})
export class Status {
  readonly value = input.required<string>();
}

@Component({
  selector: 'app-pager',
  template: `
    <div class="pager">
      <button type="button" [disabled]="page() === 0" (click)="go.emit(page() - 1)">Previous</button>
      <span>Page {{ page() + 1 }} of {{ pages() }} ({{ total() }} in total)</span>
      <button type="button" [disabled]="page() + 1 >= pages()" (click)="go.emit(page() + 1)">Next</button>
    </div>
  `,
})
export class Pager {
  readonly page = input.required<number>();
  readonly size = input.required<number>();
  readonly total = input.required<number>();
  readonly go = output<number>();
  protected readonly pages = computed(() => Math.max(1, Math.ceil(this.total() / this.size())));
}
