import { Injectable } from '@angular/core';

/**
 * Conserva la fecha seleccionada en recepción durante la navegación interna.
 */
@Injectable({ providedIn: 'root' })
export class ReceptionNavigationStateService {
  private selectedDate: string | null = null;
  private reservationSearchTerm: string = '';

  getSelectedDate(): string | null {
    return this.selectedDate;
  }

  setSelectedDate(date: string): void {
    this.selectedDate = date;
  }

  getReservationSearchTerm(): string {
    return this.reservationSearchTerm;
  }

  setReservationSearchTerm(searchTerm: string): void {
    this.reservationSearchTerm = searchTerm;
  }
}
