import { CommonModule } from '@angular/common';
import { Component, Input } from '@angular/core';
import { LucideDynamicIcon } from '@lucide/angular';
import { DateFormatPipe } from '../core/date-format.pipe';
import { getSharedDogPhotoUrl } from '../core/dog-photo.util';
import { ReceptionReservationDetail } from '../core/operational.models';
import { DogAvatarComponent } from './dog-avatar.component';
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
  imports: [CommonModule, LucideDynamicIcon, DogAvatarComponent, DateFormatPipe],
  templateUrl: './reception-reservation-header.component.html',
  styleUrl: './reception-reservation-header.component.scss'
})
export class ReceptionReservationHeaderComponent {
  @Input() reservation!: ReceptionReservationDetail;
  @Input() titleLevel: 'h1' | 'h2' = 'h1';
  @Input() staySummary: string | null = null;
  @Input() showTutorPhone: boolean = false;

  dogPhotoUrl(dogId: number): string {
    return getSharedDogPhotoUrl(dogId);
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

  formatPhone(phone: string): string {
    const trimmedPhone = phone.trim();
    const digits = trimmedPhone.replace(/\D/g, '');
    const groupedDigits = digits.replace(/\B(?=(\d{3})+(?!\d))/g, ' ');
    return `${trimmedPhone.startsWith('+') ? '+' : ''}${groupedDigits}`;
  }
}
