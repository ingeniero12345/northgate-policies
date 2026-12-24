import { Routes } from '@angular/router';
import { PolicyDetail } from './policies/policy-detail';
import { PolicySearch } from './policies/policy-search';
import { QuoteDetail } from './quotes/quote-detail';
import { QuoteForm } from './quotes/quote-form';
import { QuoteList } from './quotes/quote-list';

export const routes: Routes = [
  { path: '', pathMatch: 'full', redirectTo: 'policies' },
  { path: 'policies', component: PolicySearch, title: 'Policies' },
  { path: 'policies/:policyNumber', component: PolicyDetail, title: 'Policy' },
  { path: 'quotes', component: QuoteList, title: 'Quotes' },
  { path: 'quotes/new', component: QuoteForm, title: 'New quote' },
  { path: 'quotes/:id', component: QuoteDetail, title: 'Quote' },
  { path: '**', redirectTo: 'policies' },
];
