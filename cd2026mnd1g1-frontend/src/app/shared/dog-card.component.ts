import { Component, EventEmitter, Input, Output } from '@angular/core';
import { LucideDynamicIcon, LucideIconData } from '@lucide/angular';
import { DogAvatarComponent } from './dog-avatar.component';

/**
 * Tarjeta horizontal reutilizable para presentar información operativa de un perro.
 */
@Component({
  selector: 'app-dog-card',
  standalone: true,
  imports: [DogAvatarComponent, LucideDynamicIcon],
  templateUrl: './dog-card.component.html',
  styleUrl: './dog-card.component.scss'
})
export class DogCardComponent {
  @Input({ required: true }) dogName: string = '';
  @Input({ required: true }) photoUrl!: string | null;
  @Input() avatarIcon: LucideIconData | null = null;
  @Input() fallbackText: string = '🐶';
  @Input() fallbackBackground: string | null = null;
  @Input() fallbackColor: string | null = null;
  @Input() fallbackFontSize: string | null = null;
  @Input() cancelled: boolean = false;
  @Output() photoError: EventEmitter<void> = new EventEmitter<void>();
}
