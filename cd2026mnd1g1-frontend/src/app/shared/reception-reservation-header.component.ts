import { CommonModule } from '@angular/common';
import { Component, Input } from '@angular/core';
import { LucideDynamicIcon } from '@lucide/angular';
import { getSharedDogPhotoUrl } from '../core/dog-photo.util';
import { ReceptionReservationDetail } from '../core/operational.models';
import {
  getModalityIndicator,
  getPresenceIndicatorForReservation,
  getReservationStatusLabel
} from '../main/reservation-presentation.config';

/**
 * Presenta la identidad del perro y el estado de su reserva de recepción.
 */
@Component({
  selector: 'app-reception-reservation-header',
  standalone: true,
  imports: [CommonModule, LucideDynamicIcon],
  templateUrl: './reception-reservation-header.component.html',
  styleUrl: './reception-reservation-header.component.scss'
})
export class ReceptionReservationHeaderComponent {
  @Input() reservation!: ReceptionReservationDetail;
  @Input() titleLevel: 'h1' | 'h2' = 'h1';
  @Input() staySummary: string | null = null;

  dogPhotoFailed: boolean = false;

  dogPhotoUrl(dogId: number): string {
    return getSharedDogPhotoUrl(dogId);
  }

  onDogPhotoError(): void {
    this.dogPhotoFailed = true;
  }

  modalityIndicator(modality: ReceptionReservationDetail['modality']): ReturnType<typeof getModalityIndicator> {
    return getModalityIndicator(modality);
  }

  presenceIndicator(item: ReceptionReservationDetail): ReturnType<typeof getPresenceIndicatorForReservation> {
    return getPresenceIndicatorForReservation(item.status, item.presence.status);
  }

  statusLabel(status: ReceptionReservationDetail['status']): string {
    return getReservationStatusLabel(status);
  }

  formatDate(date: string): string {
    return new Intl.DateTimeFormat('es-ES', {
      weekday: 'long',
      day: 'numeric',
      month: 'long',
      year: 'numeric',
      timeZone: 'UTC'
    }).format(new Date(`${date}T12:00:00Z`));
  }
}
