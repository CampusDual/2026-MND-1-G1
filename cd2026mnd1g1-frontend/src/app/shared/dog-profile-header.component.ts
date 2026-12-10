import { Component, EventEmitter, Input, Output } from '@angular/core';
import { LucideDynamicIcon } from '@lucide/angular';
import { ModalityIndicator, PresenceIndicator } from '../main/reservation-presentation.config';
import { DogAvatarComponent } from './dog-avatar.component';

/**
 * Cabecera reutilizable de ficha diaria de un perro.
 */
@Component({
  selector: 'app-dog-profile-header',
  standalone: true,
  imports: [DogAvatarComponent, LucideDynamicIcon],
  template: `
    <header class="dog-profile-header">
      <app-dog-avatar class="dog-profile-avatar" [dogName]="dogName" [photoUrl]="photoUrl"
        [fallbackText]="dogName.charAt(0)" (photoError)="photoError.emit()"></app-dog-avatar>
      <div class="dog-profile-title">
        <h1>{{ dogName }}</h1>
        <p>{{ tutorName || 'Tutor no asignado' }} · {{ groupName || 'Grupo no indicado' }}
          @if (arrivalTime) { · Llegó a las {{ arrivalTime }} }
        </p>
      </div>
      <div class="dog-profile-actions">
        <div class="dog-profile-badges">
          @if (modality; as item) {
            <span class="dog-profile-badge modality-badge">
              @if (item.icon; as icon) { <svg [lucideIcon]="icon" aria-hidden="true"></svg> }
              {{ item.label }}
            </span>
          }
          @if (presence; as item) {
            <span class="dog-profile-badge presence-badge">
              <svg [lucideIcon]="item.icon" aria-hidden="true"></svg>{{ item.label }}
            </span>
          }
        </div>
        <div class="dog-profile-buttons"><ng-content></ng-content></div>
      </div>
    </header>
  `,
  styles: [`
    :host{display:block}
    .dog-profile-header{display:grid;grid-template-columns:80px minmax(0,1fr) minmax(280px,auto);align-items:center;gap:1rem;margin:1.1rem 0 1.35rem}
    .dog-profile-avatar{width:80px;height:80px;border-radius:50%;background:#fff4e8;font-size:2rem}
    .dog-profile-title{min-width:0}
    .dog-profile-title h1{margin:0;color:var(--navy);font-size:clamp(1.7rem,3vw,2.25rem);font-weight:800;letter-spacing:-.04em}
    .dog-profile-title p{margin:.35rem 0 0;color:var(--page-secondary-text);font-size:.84rem}
    .dog-profile-actions{display:grid;justify-items:end;gap:.65rem}
    .dog-profile-badges,.dog-profile-buttons{display:flex;align-items:center;justify-content:flex-end;flex-wrap:wrap;gap:.45rem}
    .dog-profile-badge{display:inline-flex;align-items:center;gap:.3rem;padding:.32rem .5rem;border:1px solid transparent;border-radius:99px;font-size:.7rem;font-weight:700;line-height:1.25}
    .dog-profile-badge svg{width:.82rem;height:.82rem;flex:none}
    .modality-badge{border-color:var(--line);color:var(--navy);background:#fff}
    .presence-badge{color:var(--accent);background:var(--brand-light)}
    @media(max-width:850px){.dog-profile-header{grid-template-columns:80px minmax(0,1fr)}.dog-profile-actions{grid-column:1/-1;justify-items:start}.dog-profile-badges,.dog-profile-buttons{justify-content:flex-start}}
    @media(max-width:480px){.dog-profile-header{grid-template-columns:64px minmax(0,1fr);gap:.75rem}.dog-profile-avatar{width:64px;height:64px}.dog-profile-title h1{font-size:1.45rem}.dog-profile-title p{font-size:.76rem}.dog-profile-badges,.dog-profile-buttons{gap:.35rem}}
  `]
})
export class DogProfileHeaderComponent {
  @Input({ required: true }) dogName: string = '';
  @Input({ required: true }) photoUrl: string | null = null;
  @Input() tutorName: string | null = null;
  @Input() groupName: string | null = null;
  @Input() arrivalTime: string | null = null;
  @Input() modality: ModalityIndicator | null = null;
  @Input() presence: PresenceIndicator | null = null;
  @Output() photoError: EventEmitter<void> = new EventEmitter<void>();
}
