import { Component, Input } from '@angular/core';
import { LucideDynamicIcon, LucideInfo, LucideTriangleAlert } from '@lucide/angular';
import {
  CaregiverDogDetail,
  ReceptionDog,
  ReceptionReservationDetail
} from '../core/operational.models';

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
  @Input() reservation: ReceptionReservationDetail | null = null;
  @Input() dog: ReceptionDog | null = null;
  @Input() caregiverDog: CaregiverDogDetail | null = null;
  @Input() embedded: boolean = false;
  @Input() title: string = 'Información de cuidados registrada';

  readonly infoIcon = LucideInfo.icon;
  readonly allergyAlertIcon = LucideTriangleAlert.icon;

  get careDog(): ReceptionDog | null {
    return this.dog ?? this.reservation?.dog ?? null;
  }

  allCareInformationFromTutor(dog: ReceptionDog): boolean {
    const sources: boolean[] = [];
    if (dog.temperament?.trim()) {
      sources.push(dog.temperamentDeclaredByTutor);
    }
    if (dog.feedingInstructions?.trim()) {
      sources.push(dog.feedingDeclaredByTutor);
    }
    if (dog.allergies.length > 0) {
      sources.push(dog.allergies.every((allergy) => allergy.declaredByTutor));
    }
    if (dog.medications.length > 0) {
      sources.push(dog.medications.every((medication) => medication.declaredByTutor));
    }
    return sources.length > 0 && sources.every(Boolean);
  }

  allergiesFromTutor(dog: ReceptionDog): boolean {
    return dog.allergies.length > 0
      && dog.allergies.every((allergy) => allergy.declaredByTutor);
  }

  medicationsFromTutor(dog: ReceptionDog): boolean {
    return dog.medications.length > 0
      && dog.medications.every((medication) => medication.declaredByTutor);
  }

  showSectionSource(dog: ReceptionDog, declaredByTutor: boolean): boolean {
    return declaredByTutor && !this.allCareInformationFromTutor(dog);
  }
}
