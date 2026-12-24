import { provideHttpClient, withInterceptors } from '@angular/common/http';
import { HttpTestingController, provideHttpClientTesting } from '@angular/common/http/testing';
import { ComponentFixture, TestBed } from '@angular/core/testing';
import { Router, provideRouter } from '@angular/router';
import { AgentStore, agentInterceptor } from '../core/agent';
import { QuoteForm } from './quote-form';

describe('QuoteForm', () => {
  let fixture: ComponentFixture<QuoteForm>;
  let http: HttpTestingController;
  let page: HTMLElement;

  const type = (selector: string, value: string) => {
    const input = page.querySelector<HTMLInputElement>(selector)!;
    input.value = value;
    input.dispatchEvent(new Event('input'));
  };
  const submit = () => page.querySelector('form')!.dispatchEvent(new Event('submit'));

  beforeEach(async () => {
    TestBed.configureTestingModule({
      providers: [
        provideRouter([]),
        provideHttpClient(withInterceptors([agentInterceptor])),
        provideHttpClientTesting(),
      ],
    });
    TestBed.inject(AgentStore).set('José');
    fixture = TestBed.createComponent(QuoteForm);
    http = TestBed.inject(HttpTestingController);
    page = fixture.nativeElement;
    http.expectOne('/api/reference').flush({
      today: '2027-01-01',
      maxStartDate: '2027-03-02',
      minInsuredValue: 10000,
      maxInsuredValue: 2000000,
      businessTypes: [{ code: 'WORKSHOP', label: 'Workshop', rate: 4.5, reviewLimit: 400000 }],
    });
    await fixture.whenStable();
  });

  afterEach(() => http.verify());

  it('sends the quote with the agent and opens it', async () => {
    const navigate = vi.spyOn(TestBed.inject(Router), 'navigate').mockResolvedValue(true);
    type('input[formControlName=businessName]', 'Taller Sol');
    type('input[type=number]', '100000');
    submit();
    const request = http.expectOne('/api/quotes');
    expect(request.request.headers.get('X-Agent')).toBe('Jos%C3%A9');
    expect(request.request.body).toEqual({
      businessName: 'Taller Sol',
      businessType: null,
      insuredValue: 100000,
      startDate: '2027-01-01',
    });
    request.flush({ id: 7 });
    expect(navigate).toHaveBeenCalledWith(['/quotes', 7]);
  });

  it('shows each API error next to its field and keeps what was typed', async () => {
    type('input[type=number]', '5');
    submit();
    http.expectOne('/api/quotes').flush(
      { code: 'VALIDATION_FAILED', detail: 'x', errors: [{ field: 'insuredValue', message: 'must be more' }] },
      { status: 400, statusText: 'Bad Request' },
    );
    await fixture.whenStable();
    expect(page.querySelector('app-field[name=insuredValue] .field-error')?.textContent).toContain('must be more');
    expect(page.querySelector<HTMLInputElement>('input[type=number]')!.value).toBe('5');
  });

  it('warns when the quote will need a review', async () => {
    const select = page.querySelector('select')!;
    select.selectedIndex = 1;
    select.dispatchEvent(new Event('change'));
    type('input[type=number]', '400000');
    await fixture.whenStable();
    expect(page.querySelector('.notice')).toBeNull();
    type('input[type=number]', '400000.01');
    await fixture.whenStable();
    expect(page.querySelector('.notice')).not.toBeNull();
  });
});
