import { Component, Input } from '@angular/core';
import { LucideDynamicIcon, LucideInfo, LucideTriangleAlert } from '@lucide/angular';
import { ReceptionReservationDetail } from '../core/operational.models';

/**
 * Muestra los cuidados del perro y la procedencia de la información registrada.
 */
@Component({
  selector: 'app-reservation-care-card',
  standalone: true,
  imports: [LucideDynamicIcon],
  templateUrl: './reservation-care-card.component.html',
  styleUrl: './reservation-care-card.component.scss'
})
export class ReservationCareCardComponent {
  @Input() reservation!: ReceptionReservationDetail;

  readonly infoIcon = LucideInfo.icon;
  readonly allergyAlertIcon = LucideTriangleAlert.icon;

  allCareInformationFromTutor(item: ReceptionReservationDetail): boolean {
    const sources: boolean[] = [];
    if (item.dog.temperament?.trim()) {
      sources.push(item.dog.temperamentDeclaredByTutor);
    }
    if (item.dog.feedingInstructions?.trim()) {
      sources.push(item.dog.feedingDeclaredByTutor);
    }
    if (item.dog.allergies.length > 0) {
      sources.push(item.dog.allergies.every((allergy) => allergy.declaredByTutor));
    }
    if (item.dog.medications.length > 0) {
      sources.push(item.dog.medications.every((medication) => medication.declaredByTutor));
    }
    return sources.length > 0 && sources.every(Boolean);
  }

  allergiesFromTutor(item: ReceptionReservationDetail): boolean {
    return item.dog.allergies.length > 0
      && item.dog.allergies.every((allergy) => allergy.declaredByTutor);
  }

  medicationsFromTutor(item: ReceptionReservationDetail): boolean {
    return item.dog.medications.length > 0
      && item.dog.medications.every((medication) => medication.declaredByTutor);
  }

  showSectionSource(item: ReceptionReservationDetail, declaredByTutor: boolean): boolean {
    return declaredByTutor && !this.allCareInformationFromTutor(item);
  }
}
