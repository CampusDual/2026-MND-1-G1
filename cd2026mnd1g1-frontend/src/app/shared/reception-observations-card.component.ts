import { Component, EventEmitter, Input, Output } from '@angular/core';
import { FormsModule } from '@angular/forms';

/**
 * Formulario compartido de observaciones para las operaciones de recepción.
 */
@Component({
  selector: 'app-reception-observations-card',
  standalone: true,
  imports: [FormsModule],
  template: `
    <form class="detail-card observation-card" (ngSubmit)="confirm.emit()">
      <h2>{{ title }}</h2>
      <label for="reception-observations">{{ label }}</label>
      <textarea id="reception-observations" name="observations" rows="5" maxlength="2000"
                [ngModel]="observations" (ngModelChange)="observationsChange.emit($event)"
                [placeholder]="placeholder"></textarea>
      <div class="observation-meta">
        @if (hint) {
          <p>{{ hint }}</p>
        }
        <span>{{ observations.length }} / 2000</span>
      </div>
      <div class="actions">
        <button type="button" class="app-secondary-action" [disabled]="isSaving" (click)="cancel.emit()">
          Cancelar
        </button>
        <button type="submit" class="app-primary-action" [disabled]="isSaving || observations.length > 2000 || submitDisabled">
          {{ isSaving ? savingLabel : submitLabel }}
        </button>
      </div>
    </form>
  `,
  styles: [`
    .detail-card{display:grid;gap:.55rem;margin:.8rem 0;padding:1rem 1.2rem;border:1px solid var(--page-border);border-radius:var(--page-card-radius);background:var(--page-surface)}
    h2{margin:0 0 .25rem;font-size:1rem}
    label{color:#344f5c;font-size:.82rem;font-weight:700}
    textarea{width:100%;min-height:7rem;padding:.65rem .75rem;border:1px solid #dce6e9;border-radius:8px;color:#294453;background:#fff;font:inherit;font-size:.86rem;resize:vertical}
    textarea:focus{border-color:var(--accent);outline:2px solid var(--brand-light);outline-offset:1px}
    .observation-meta{display:flex;align-items:flex-start;justify-content:space-between;gap:1rem;color:#718384;font-size:.76rem}
    .observation-meta p{margin:0}
    .observation-meta span{flex:none}
    .actions{display:flex;justify-content:flex-end;gap:.55rem;margin-top:.3rem}
    .app-secondary-action{min-height:2.4rem;padding:.62rem .85rem;border:1px solid #dce6e9;border-radius:8px;color:#3c5867;background:#fff;font-size:.82rem}
    .app-secondary-action:hover{border-color:#c4d2d1;color:var(--navy);background:#f2f6f7}
    .app-secondary-action:active{background:var(--brand-light)}
    @media(max-width:600px){.detail-card{padding:.95rem}.actions{flex-wrap:wrap}.actions button{flex:1}}
  `]
})
export class ReceptionObservationsCardComponent {
  @Input() title: string = 'Observaciones';
  @Input() label: string = 'Observaciones (opcionales)';
  @Input() placeholder: string = '';
  @Input() hint: string = '';
  @Input() observations: string = '';
  @Input() submitLabel: string = 'Confirmar';
  @Input() savingLabel: string = 'Guardando...';
  @Input() isSaving: boolean = false;
  @Input() submitDisabled: boolean = false;
  @Output() observationsChange: EventEmitter<string> = new EventEmitter<string>();
  @Output() cancel: EventEmitter<void> = new EventEmitter<void>();
  @Output() confirm: EventEmitter<void> = new EventEmitter<void>();
}
