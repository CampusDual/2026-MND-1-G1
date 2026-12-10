import { Component, Input } from '@angular/core';
import { CommonModule } from '@angular/common';
import { LucideDynamicIcon } from '@lucide/angular';
import { NotificationVisualStyle } from '../core/notification-style.config';

/**
 * Presenta una actividad con icono, texto, hora y gravedad opcional.
 */
@Component({
  selector: 'app-activity-item',
  standalone: true,
  imports: [CommonModule, LucideDynamicIcon],
  templateUrl: './activity-item.component.html',
  styleUrl: './activity-item.component.scss'
})
export class ActivityItemComponent {
  @Input({ required: true }) visualStyle!: NotificationVisualStyle;
  @Input({ required: true }) title: string = '';
  @Input({ required: true }) time: string = '';
  @Input() description: string | null = null;
  @Input() badge: NotificationVisualStyle | null = null;
  @Input() unread: boolean = false;
}
