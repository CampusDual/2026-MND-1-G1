import { Component, Input } from '@angular/core';
import { LucideDynamicIcon, LucideIconData, LucideLogIn, LucideLogOut } from '@lucide/angular';

/**
 * Muestra el título y el icono de una operación de recepción.
 */
@Component({
  selector: 'app-reception-action-heading',
  standalone: true,
  imports: [LucideDynamicIcon],
  template: `
    <header class="action-heading">
      <svg [lucideIcon]="actionIcon" aria-hidden="true"></svg>
      <h1>{{ actionLabel }}</h1>
    </header>
  `,
  styles: [`
    .action-heading{display:flex;align-items:center;gap:.65rem;margin:0 0 1.1rem;color:var(--navy)}
    .action-heading h1{margin:0;font-size:clamp(1.8rem,3vw,2.4rem);letter-spacing:-.04em}
    .action-heading svg{width:1.45rem;height:1.45rem;flex:none}
    @media(max-width:650px){.action-heading h1{font-size:1.8rem}}
  `]
})
export class ReceptionActionHeadingComponent {
  @Input({ required: true }) action: 'ARRIVAL' | 'DEPARTURE' = 'ARRIVAL';

  get actionLabel(): string {
    return this.action === 'ARRIVAL' ? 'Registrar llegada' : 'Registrar salida';
  }

  get actionIcon(): LucideIconData {
    return this.action === 'ARRIVAL' ? LucideLogIn.icon : LucideLogOut.icon;
  }
}
