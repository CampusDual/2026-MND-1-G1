import { Component, EventEmitter, Input, OnChanges, Output, SimpleChanges } from '@angular/core';

/**
 * Muestra la foto de un perro y conserva un avatar genérico si no está disponible.
 */
@Component({
  selector: 'app-dog-avatar',
  standalone: true,
  template: `
    @if (photoUrl && !photoFailed) {
      <img [src]="photoUrl" [alt]="'Foto de ' + dogName" (error)="onPhotoError()">
    } @else {
      <span
        class="fallback"
        role="img"
        [attr.aria-label]="'Foto no disponible para ' + dogName"
        [style.background-color]="fallbackBackground"
        [style.color]="fallbackColor"
        [style.font-size]="fallbackFontSize"
        [style.font-weight]="fallbackFontWeight"
        [style.border-radius]="fallbackBorderRadius">
        {{ fallbackText }}
      </span>
    }
  `,
  styles: [`
    :host {
      display: grid;
      flex: none;
      overflow: hidden;
      place-items: center;
    }

    img,
    .fallback {
      display: block;
      width: 100%;
      height: 100%;
      object-fit: cover;
    }

    .fallback {
      display: grid;
      place-items: center;
      color: inherit;
      background: inherit;
      font: inherit;
    }
  `]
})
export class DogAvatarComponent implements OnChanges {
  @Input() dogName: string = '';
  @Input({ required: true }) photoUrl!: string | null;
  @Input() fallbackText: string = '🐶';
  @Input() fallbackBackground: string | null = null;
  @Input() fallbackColor: string | null = null;
  @Input() fallbackFontSize: string | null = null;
  @Input() fallbackFontWeight: string | null = null;
  @Input() fallbackBorderRadius: string | null = null;
  @Output() photoError: EventEmitter<void> = new EventEmitter<void>();

  photoFailed: boolean = false;

  ngOnChanges(changes: SimpleChanges): void {
    if (changes['photoUrl'] || changes['dogName']) {
      this.photoFailed = false;
    }
  }

  onPhotoError(): void {
    if (!this.photoFailed) {
      this.photoFailed = true;
      this.photoError.emit();
    }
  }
}
