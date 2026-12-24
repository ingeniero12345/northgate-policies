import { Component, inject } from '@angular/core';
import { RouterLink, RouterLinkActive, RouterOutlet } from '@angular/router';
import { AgentStore } from './core/agent';

@Component({
  selector: 'app-root',
  imports: [RouterOutlet, RouterLink, RouterLinkActive],
  template: `
    <header class="topbar">
      <strong>Northgate Cover</strong>
      <nav aria-label="Main">
        <a routerLink="/policies" routerLinkActive="active">Policies</a>
        <a routerLink="/quotes" routerLinkActive="active">Quotes</a>
      </nav>
      <label class="agent">
        Agent
        <input
          [value]="agent.name()"
          (input)="agent.set($any($event.target).value)"
          maxlength="80"
          placeholder="Your name"
          autocomplete="off"
        />
      </label>
    </header>
    <main><router-outlet /></main>
  `,
})
export class App {
  protected readonly agent = inject(AgentStore);
}
