import { CommonModule } from '@angular/common';
import { Component, EventEmitter, Input, Output } from '@angular/core';
import { LucideDynamicIcon, LucideIconData } from '@lucide/angular';

export interface ActivityFilterOption {
  id: string;
  label: string;
  count: number;
  icon?: LucideIconData;
}

/**
 * Muestra chips accesibles para filtrar una lista de actividades.
 */
@Component({
  selector: 'app-activity-filter-group',
  standalone: true,
  imports: [CommonModule, LucideDynamicIcon],
  template: `
    <div class="activity-filters" role="group" [attr.aria-label]="ariaLabel">
      @for (option of options; track option.id) {
        <button type="button" class="activity-filter"
          [class.selected]="selected === option.id"
          [attr.aria-pressed]="selected === option.id"
          (click)="select(option.id)">
          @if (option.icon) { <svg [lucideIcon]="option.icon" aria-hidden="true"></svg> }
          {{ option.label }} ({{ option.count }})
        </button>
      }
    </div>
  `,
  styles: [`
    .activity-filters{display:flex;flex-wrap:wrap;gap:.5rem;margin:0 0 1.25rem}
    .activity-filter{display:inline-flex;min-height:2.4rem;align-items:center;justify-content:center;gap:.4rem;padding:.45rem .75rem;border:1px solid var(--page-border);border-radius:999px;color:var(--detail-link-text);background:var(--page-surface);font:inherit;font-size:.8rem;font-weight:650;cursor:pointer;transition:color .15s ease,background-color .15s ease,border-color .15s ease}
    .activity-filter svg{width:1rem;height:1rem}
    .activity-filter:hover,.activity-filter.selected{border-color:var(--action-soft-border);color:var(--action-soft-text);background:var(--action-soft-background)}
    .activity-filter:focus-visible{outline:3px solid var(--teal);outline-offset:3px}
    @media(prefers-reduced-motion:reduce){.activity-filter{transition:none}}
  `]
})
export class ActivityFilterGroupComponent {
  @Input({ required: true }) options: ActivityFilterOption[] = [];
  @Input({ required: true }) selected: string = '';
  @Input() ariaLabel: string = 'Filtrar actividades';
  @Output() selectedChange: EventEmitter<string> = new EventEmitter<string>();

  select(id: string): void {
    this.selectedChange.emit(id);
  }
}
