import { CommonModule } from '@angular/common';
import { HttpErrorResponse } from '@angular/common/http';
import { Component, OnInit } from '@angular/core';
import { ActivatedRoute, Router } from '@angular/router';
import { FormsModule } from '@angular/forms';
import { LucideDynamicIcon, LucideInfo, LucideTriangleAlert } from '@lucide/angular';
import { AuthService } from '../core/auth.service';
import { DaycareOperationsService } from '../core/daycare-operations.service';
import { getSharedDogPhotoUrl } from '../core/dog-photo.util';
import { ReceptionNavigationStateService } from '../core/reception-navigation-state.service';
import {
  ReceptionDepartureData,
  ReceptionDepartureRequest,
  ReceptionReservationDetail
} from '../core/operational.models';
import {
  getModalityIndicator,
  getPresenceIndicatorForReservation,
  getReservationStatusLabel
} from './reservation-presentation.config';

/**
 * Muestra el detalle y permite registrar las operaciones de recepción de una reserva.
 */
@Component({
  selector: 'app-reservation-detail',
  standalone: true,
  imports: [CommonModule, FormsModule, LucideDynamicIcon],
  templateUrl: './reservation-detail.component.html',
  styleUrl: './reservation-detail.component.scss'
})
export class ReservationDetailComponent implements OnInit {
  reservation: ReceptionReservationDetail | null = null;
  isLoading: boolean = true;
  hasAccessError: boolean = false;
  errorMessage: string = '';
  arrivalObservations: string = '';
  departureObservations: string = '';
  departureData: ReceptionDepartureData | null = null;
  collectorType: 'TUTOR' | 'PERSONA_AUTORIZADA' = 'TUTOR';
  authorizedPersonId: number | null = null;
  activeAction: 'ARRIVAL' | 'DEPARTURE' | null = null;
  isLoadingDepartureData: boolean = false;
  isSaving: boolean = false;
  actionError: string = '';
  actionNotice: string = '';
  dogPhotoFailed: boolean = false;
  readonly infoIcon = LucideInfo.icon;
  readonly allergyAlertIcon = LucideTriangleAlert.icon;

  constructor(
    private readonly authService: AuthService,
    private readonly daycareOperationsService: DaycareOperationsService,
    private readonly route: ActivatedRoute,
    private readonly router: Router,
    private readonly navigationState: ReceptionNavigationStateService
  ) {}

  ngOnInit(): void {
    if (this.route.snapshot.queryParamMap.has('date')) {
      void this.router.navigate([], {
        relativeTo: this.route,
        queryParams: { date: null },
        queryParamsHandling: 'merge',
        replaceUrl: true
      });
    }

    const reservationId: number = Number(this.route.snapshot.paramMap.get('id'));
    if (!Number.isSafeInteger(reservationId) || reservationId <= 0) {
      this.isLoading = false;
      this.errorMessage = 'No se encontró la reserva solicitada.';
      return;
    }

    this.daycareOperationsService.getReceptionReservation(reservationId).subscribe({
      next: (reservation: ReceptionReservationDetail) => {
        this.reservation = reservation;
        this.isLoading = false;
      },
      error: (error: HttpErrorResponse) => this.handleError(error)
    });
  }

  statusLabel(status: ReceptionReservationDetail['status']): string {
    return getReservationStatusLabel(status);
  }

  modalityIndicator(modality: ReceptionReservationDetail['modality']): ReturnType<typeof getModalityIndicator> {
    return getModalityIndicator(modality);
  }

  presenceIndicator(item: ReceptionReservationDetail): ReturnType<typeof getPresenceIndicatorForReservation> {
    return getPresenceIndicatorForReservation(item.status, item.presence.status);
  }

  canRegisterArrival(item: ReceptionReservationDetail): boolean {
    return !this.isSaving
      && item.date === this.getTodayDateInCenterZone()
      && item.status === 'CONFIRMADA'
      && item.presence.status === 'SIN_ENTRADA_REGISTRADA';
  }

  canRegisterDeparture(item: ReceptionReservationDetail): boolean {
    return !this.isSaving
      && item.status === 'EN_CURSO'
      && item.presence.status === 'EN_EL_CENTRO'
      && item.presence.lastEntryAt !== null;
  }

  dogPhotoUrl(dogId: number): string {
    return getSharedDogPhotoUrl(dogId);
  }

  onDogPhotoError(): void {
    this.dogPhotoFailed = true;
  }

  dogSizeLabel(size: ReceptionReservationDetail['dog']['size']): string {
    return `${size.charAt(0)}${size.slice(1).toLowerCase()}`;
  }

  dogAge(birthDate: string): string {
    if (!/^\d{4}-\d{2}-\d{2}$/.test(birthDate)) {
      return 'Fecha no válida';
    }
    const birth: Date = new Date(`${birthDate}T00:00:00Z`);
    if (Number.isNaN(birth.getTime()) || birth.toISOString().slice(0, 10) !== birthDate) {
      return 'Fecha no válida';
    }
    const now: Date = new Date();
    let months: number = (now.getUTCFullYear() - birth.getUTCFullYear()) * 12
      + now.getUTCMonth() - birth.getUTCMonth();
    if (now.getUTCDate() < birth.getUTCDate()) {
      months -= 1;
    }
    if (months < 0) {
      return 'Edad no disponible';
    }
    const years: number = Math.floor(months / 12);
    if (years > 0) {
      return `${years} ${years === 1 ? 'año' : 'años'}`;
    }
    return months === 0 ? 'Menos de un mes' : `${months} ${months === 1 ? 'mes' : 'meses'}`;
  }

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

  birthDateTitle(birthDate: string): string {
    return this.dogAge(birthDate) === 'Fecha no válida'
      ? birthDate
      : this.formatDate(birthDate);
  }

  openArrivalForm(): void {
    if (!this.reservation || !this.canRegisterArrival(this.reservation)) {
      return;
    }
    this.activeAction = 'ARRIVAL';
    this.actionError = '';
    this.actionNotice = '';
  }

  openDepartureForm(): void {
    const item: ReceptionReservationDetail | null = this.reservation;
    if (!item || !this.canRegisterDeparture(item) || this.isLoadingDepartureData) {
      return;
    }
    this.activeAction = 'DEPARTURE';
    this.actionError = '';
    this.actionNotice = '';
    this.isLoadingDepartureData = true;
    this.daycareOperationsService.getReceptionDepartureData(item.id).subscribe({
      next: (data: ReceptionDepartureData) => {
        this.departureData = data;
        this.collectorType = data.tutorId !== null && data.tutorName
          ? 'TUTOR'
          : 'PERSONA_AUTORIZADA';
        this.authorizedPersonId = data.authorizedPersons[0]?.id ?? null;
        this.isLoadingDepartureData = false;
      },
      error: (error: HttpErrorResponse) => {
        this.isLoadingDepartureData = false;
        this.handleActionError(error, 'No se pudieron cargar los datos de salida.');
      }
    });
  }

  cancelAction(): void {
    if (!this.isSaving) {
      this.activeAction = null;
      this.actionError = '';
    }
  }

  canSubmitDeparture(): boolean {
    const data: ReceptionDepartureData | null = this.departureData;
    if (!data || this.isSaving || this.isLoadingDepartureData || this.departureObservations.length > 2000) {
      return false;
    }
    const hasCollector: boolean = this.collectorType === 'TUTOR'
      ? data.tutorId !== null && data.tutorName !== null
      : data.authorizedPersons.some((person) => person.id === this.authorizedPersonId);
    return data.reservationStatus === 'EN_CURSO'
      && data.presenceStatus === 'EN_EL_CENTRO'
      && data.entryAt !== null
      && hasCollector;
  }

  submitArrival(): void {
    const item: ReceptionReservationDetail | null = this.reservation;
    if (!item || !this.canRegisterArrival(item) || this.arrivalObservations.length > 2000) {
      return;
    }
    this.isSaving = true;
    this.actionError = '';
    this.daycareOperationsService.registerReceptionArrival(item.id, {
      observations: this.arrivalObservations.trim() || null
    }).subscribe({
      next: () => this.refreshReservation('Llegada registrada correctamente.'),
      error: (error: HttpErrorResponse) => {
        if (error.status === 0) {
          this.verifyArrivalAfterNetworkError(item.id);
          return;
        }
        this.isSaving = false;
        this.handleActionError(error, 'No se pudo registrar la llegada.');
        if (error.status === 409) {
          this.refreshReservation();
        }
      }
    });
  }

  submitDeparture(): void {
    const item: ReceptionReservationDetail | null = this.reservation;
    if (!item || !this.canSubmitDeparture()) {
      return;
    }
    const collectorName: string = this.selectedCollectorName;
    if (!window.confirm(
      `¿Confirmas la salida de ${item.dog.name} y entregarlo a ${collectorName}?\n\n`
      + `Observaciones: ${this.departureObservations.trim() || 'Ninguna'}`
    )) {
      return;
    }
    const request: ReceptionDepartureRequest = {
      collectorType: this.collectorType,
      authorizedPersonId: this.collectorType === 'PERSONA_AUTORIZADA' ? this.authorizedPersonId : null,
      observations: this.departureObservations.trim() || null
    };
    this.isSaving = true;
    this.actionError = '';
    this.daycareOperationsService.registerReceptionDeparture(item.id, request).subscribe({
      next: () => this.refreshReservation('Salida registrada correctamente.'),
      error: (error: HttpErrorResponse) => {
        if (error.status === 0) {
          this.verifyDepartureAfterNetworkError(item.id);
          return;
        }
        this.isSaving = false;
        this.handleActionError(error, 'No se pudo registrar la salida.');
        if (error.status === 409) {
          this.refreshReservation();
        }
      }
    });
  }

  get selectedCollectorName(): string {
    if (!this.departureData) {
      return '';
    }
    if (this.collectorType === 'TUTOR') {
      return this.departureData.tutorName ?? '';
    }
    return this.departureData.authorizedPersons
      .find((person) => person.id === this.authorizedPersonId)?.name ?? '';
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

  formatDateTime(dateTime: string): string {
    const [date, time] = dateTime.split('T');
    const displayTime: string = time?.slice(0, 5) ?? '';
    return `${this.formatDate(date)}, ${displayTime}`;
  }

  backToList(): void {
    if (!this.navigationState.getSelectedDate()) {
      this.navigationState.setSelectedDate(this.getTodayDateInCenterZone());
    }
    this.router.navigate(['/tablero-diario']);
  }

  logout(): void {
    this.authService.logout();
    this.router.navigate(['/login']);
  }

  private handleError(error: HttpErrorResponse): void {
    this.isLoading = false;
    if (error.status === 401) {
      const returnUrl: string = this.router.url;
      this.authService.logout();
      this.router.navigate(['/login'], { queryParams: { returnUrl } });
      return;
    }
    if (error.status === 403) {
      this.hasAccessError = true;
      return;
    }
    this.errorMessage = error.status === 404
      ? 'No se encontró la reserva solicitada.'
      : 'No se pudo cargar el detalle. Comprueba la conexión e inténtalo de nuevo.';
  }

  private refreshReservation(notice: string = ''): void {
    const reservationId: number | undefined = this.reservation?.id;
    if (reservationId === undefined) {
      this.isSaving = false;
      this.actionError = 'No se pudo identificar la reserva para actualizar su estado.';
      return;
    }
    this.daycareOperationsService.getReceptionReservation(reservationId).subscribe({
      next: (reservation: ReceptionReservationDetail) => {
        this.reservation = reservation;
        this.isSaving = false;
        this.activeAction = null;
        this.actionNotice = notice;
        this.departureData = null;
      },
      error: (error: HttpErrorResponse) => {
        this.isSaving = false;
        this.handleActionError(error, 'La operación se envió, pero no se pudo actualizar el estado mostrado.');
      }
    });
  }

  private verifyArrivalAfterNetworkError(reservationId: number): void {
    this.daycareOperationsService.getReceptionReservation(reservationId).subscribe({
      next: (reservation: ReceptionReservationDetail) => {
        this.reservation = reservation;
        this.isSaving = false;
        this.activeAction = null;
        this.actionNotice = reservation.presence.status === 'EN_EL_CENTRO'
          ? 'La llegada ya está registrada y se ha actualizado el estado.'
          : '';
        this.actionError = reservation.presence.status === 'EN_EL_CENTRO'
          ? ''
          : 'No se pudo confirmar si la llegada se guardó. Comprueba el estado antes de reintentar.';
      },
      error: (error: HttpErrorResponse) => {
        this.isSaving = false;
        this.handleActionError(error, 'No se pudo confirmar si la llegada se guardó. Actualiza el detalle antes de reintentar.');
      }
    });
  }

  private verifyDepartureAfterNetworkError(reservationId: number): void {
    this.daycareOperationsService.getReceptionReservation(reservationId).subscribe({
      next: (reservation: ReceptionReservationDetail) => {
        this.reservation = reservation;
        this.isSaving = false;
        this.activeAction = null;
        this.actionNotice = reservation.presence.status === 'SALIDA_REGISTRADA'
          ? 'La salida ya está registrada y se ha actualizado el estado.'
          : '';
        this.actionError = reservation.presence.status === 'SALIDA_REGISTRADA'
          ? ''
          : 'No se pudo confirmar si la salida se guardó. Comprueba el estado antes de reintentar.';
      },
      error: (error: HttpErrorResponse) => {
        this.isSaving = false;
        this.handleActionError(error, 'No se pudo confirmar si la salida se guardó. Actualiza el detalle antes de reintentar.');
      }
    });
  }

  private handleActionError(error: HttpErrorResponse, fallback: string): void {
    if (error.status === 401) {
      const returnUrl: string = this.router.url;
      this.authService.logout();
      this.router.navigate(['/login'], { queryParams: { returnUrl } });
      return;
    }
    if (error.status === 403) {
      this.actionError = 'Tu cuenta no tiene permiso para realizar esta acción.';
      return;
    }
    const serverMessage: unknown = error.error?.message;
    this.actionError = typeof serverMessage === 'string' ? serverMessage : fallback;
  }

  private getTodayDateInCenterZone(): string {
    const parts: Intl.DateTimeFormatPart[] = new Intl.DateTimeFormat('en-CA', {
      timeZone: 'Europe/Madrid',
      year: 'numeric',
      month: '2-digit',
      day: '2-digit'
    }).formatToParts(new Date());
    const values: Map<string, string> = new Map(parts.map((part) => [part.type, part.value]));
    return `${values.get('year')}-${values.get('month')}-${values.get('day')}`;
  }
}
