import { CommonModule } from '@angular/common';
import { HttpErrorResponse } from '@angular/common/http';
import { Component, ElementRef, OnDestroy, OnInit, ViewChild } from '@angular/core';
import { FormsModule } from '@angular/forms';
import { Title } from '@angular/platform-browser';
import { ActivatedRoute, Router } from '@angular/router';
import {
  LucideBuilding,
  LucideCircleCheck,
  LucideClock,
  LucideDynamicIcon,
  LucideHouse,
  LucideIconData,
  LucideScissors,
  LucideTruck,
  LucideX
} from '@lucide/angular';
import { forkJoin, Subscription } from 'rxjs';
import { AuthService } from '../core/auth.service';
import { DaycareOperationsService } from '../core/daycare-operations.service';
import { formatSpanishLongDate } from '../core/date-format.util';
import { getSharedDogPhotoUrl } from '../core/dog-photo.util';
import { getGroomingServiceCategoryIcon } from '../core/grooming-service-category.config';
import {
  AssignGroomingAppointmentRequest,
  CancelGroomingAppointmentRequest,
  GroomerAgenda,
  GroomerOption,
  GroomingAppointmentDetail,
  GroomingAppointmentLocation,
  GroomingAppointmentStatus,
  GroomingRequestOrigin,
  RescheduleGroomingAppointmentRequest
} from '../core/operational.models';
import { DogAvatarComponent } from '../shared/dog-avatar.component';
import { ReservationCareCardComponent } from '../shared/reservation-care-card.component';
import {
  GroomingAgendaBoardComponent,
  GroomingAgendaSelection
} from '../shared/grooming-agenda-board.component';
import { getGroomingAppointmentStatusIndicator } from './grooming-appointment-presentation.config';
import { GroomingAppointment } from '../core/operational.models';

type ActiveAppointmentPanel = 'ASSIGN' | 'RESCHEDULE' | null;

/**
 * Muestra el detalle y las acciones disponibles para una cita de peluquería.
 */
@Component({
  selector: 'app-grooming-request-detail',
  standalone: true,
  imports: [
    CommonModule,
    FormsModule,
    LucideDynamicIcon,
    DogAvatarComponent,
    ReservationCareCardComponent,
    GroomingAgendaBoardComponent
  ],
  templateUrl: './grooming-request-detail.component.html',
  styleUrl: './grooming-request-detail.component.scss'
})
export class GroomingRequestDetailComponent implements OnInit, OnDestroy {
  @ViewChild('cancellationDialog') private cancellationDialog?: ElementRef<HTMLDialogElement>;

  readonly buildingIcon: LucideIconData = LucideBuilding.icon;
  readonly houseIcon: LucideIconData = LucideHouse.icon;
  readonly truckIcon: LucideIconData = LucideTruck.icon;
  readonly scissorsIcon: LucideIconData = LucideScissors.icon;
  readonly clockIcon: LucideIconData = LucideClock.icon;
  readonly successIcon: LucideIconData = LucideCircleCheck.icon;
  readonly closeIcon: LucideIconData = LucideX.icon;

  appointment: GroomingAppointmentDetail | null = null;
  groomers: GroomerOption[] = [];
  agendas: GroomerAgenda[] = [];
  selectedSlot: GroomingAgendaSelection | null = null;
  selectedLocation: GroomingAppointmentLocation | '' = '';
  preferredTime: string | null = null;
  preferredGroomerId: number | null = null;
  agendaDate: string = '';
  activePanel: ActiveAppointmentPanel = null;
  cancellationReason: string = '';
  cancellationError: string = '';
  agendaError: string = '';
  assignmentError: string = '';
  successMessage: string = '';
  isLoading: boolean = true;
  isLoadingAgendas: boolean = false;
  isAssigning: boolean = false;
  isRescheduling: boolean = false;
  isCancelling: boolean = false;
  hasAccessError: boolean = false;
  errorMessage: string = '';

  private appointmentId: number = 0;
  agendaGroomerId: number | null = null;
  private agendaDateContext: string | null = null;
  private agendaReturnTo: string | null = null;
  private sourceAppointmentId: number | null = null;
  private sourceRequestId: number | null = null;
  private successTimeout: number | null = null;
  private agendaSubscription: Subscription | null = null;

  constructor(
    private readonly authService: AuthService,
    private readonly daycareOperationsService: DaycareOperationsService,
    private readonly route: ActivatedRoute,
    private readonly router: Router,
    private readonly title: Title
  ) {}

  ngOnInit(): void {
    this.readNavigationNotice();
    this.appointmentId = Number(this.route.snapshot.paramMap.get('id'));
    if (!Number.isSafeInteger(this.appointmentId) || this.appointmentId < 0) {
      this.isLoading = false;
      this.errorMessage = 'No se encontró la cita indicada.';
      return;
    }
    this.agendaGroomerId = this.readId(this.route.snapshot.queryParamMap.get('agendaGroomerId'));
    this.agendaDateContext = this.route.snapshot.queryParamMap.get('agendaDate');
    this.agendaReturnTo = this.route.snapshot.queryParamMap.get('returnTo');
    this.sourceAppointmentId = this.readId(this.route.snapshot.queryParamMap.get('sourceAppointmentId'));
    this.sourceRequestId = this.readId(this.route.snapshot.queryParamMap.get('sourceRequestId'));
    this.loadAppointment();
  }

  ngOnDestroy(): void {
    this.clearSuccessTimeout();
    this.agendaSubscription?.unsubscribe();
  }

  get todayDate(): string {
    return this.localDate(new Date());
  }

  get canAssign(): boolean {
    return this.authService.hasRole('RECEPCIONISTA')
      && this.appointment?.status === 'PENDIENTE_ASIGNACION';
  }

  get canManageAppointments(): boolean {
    return this.authService.hasRole('RECEPCIONISTA')
      && this.appointment !== null
      && this.isManageableStatus(this.appointment.status);
  }

  get canConfirmPanel(): boolean {
    return this.selectedSlot !== null
      && !this.isLoadingAgendas
      && !this.isAssigning
      && !this.isRescheduling
      && (this.activePanel !== 'ASSIGN' || this.selectedLocation !== '');
  }

  get statusIndicator(): ReturnType<typeof getGroomingAppointmentStatusIndicator> | null {
    return this.appointment === null
      ? null
      : getGroomingAppointmentStatusIndicator(this.appointment.status);
  }

  serviceCategoryIcon(serviceName: string): LucideIconData {
    return getGroomingServiceCategoryIcon(serviceName);
  }

  dogPhotoUrl(dogId: number): string {
    return getSharedDogPhotoUrl(dogId);
  }

  dogSizeLabel(size: GroomingAppointmentDetail['dog']['size']): string {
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

  birthDateTitle(birthDate: string): string {
    return this.dogAge(birthDate) === 'Fecha no válida'
      ? birthDate
      : this.formatLongDate(birthDate);
  }

  get serviceEndTime(): string {
    if (this.appointment === null) {
      return '';
    }
    const startMinutes: number = this.timeToMinutes(this.appointment.time);
    return this.formatTime(startMinutes + this.appointment.durationMinutes);
  }

  get appointmentRange(): string {
    if (this.appointment === null) {
      return '';
    }
    return `${this.formatTimeForDisplay(this.appointment.time)}–${this.formatTimeForDisplay(this.serviceEndTime)}`;
  }

  get selectedSlotEnd(): string {
    if (this.selectedSlot === null || this.appointment === null) {
      return '';
    }
    return this.formatTime(this.timeToMinutes(this.selectedSlot.time) + this.appointment.durationMinutes);
  }

  get selectedGroomerName(): string {
    return this.groomers.find((groomer: GroomerOption) => groomer.id === this.selectedSlot?.groomerId)?.name
      ?? this.appointment?.groomerName
      ?? 'Peluquero';
  }

  get groomerInitials(): string {
    const name: string = this.appointment?.groomerName?.trim() ?? '';
    const parts: string[] = name.split(/\s+/).filter(Boolean);
    const initials: string = parts.length > 1
      ? `${parts[0].charAt(0)}${parts[parts.length - 1].charAt(0)}`
      : name.slice(0, 2);
    return initials.toLocaleUpperCase('es-ES') || '—';
  }

  get selectedSlotSummary(): string {
    if (this.appointment === null || this.selectedSlot === null) {
      return '';
    }
    return `${this.appointment.dogName} · ${this.appointment.serviceNames.join(', ')} · ` +
      `${this.selectedGroomerName} · ${this.formatShortDate(this.agendaDate)}, ` +
      `${this.formatTimeForDisplay(this.selectedSlot.time)}–${this.formatTimeForDisplay(this.selectedSlotEnd)}`;
  }

  loadAppointment(): void {
    this.isLoading = true;
    this.hasAccessError = false;
    this.errorMessage = '';
    const request = this.agendaGroomerId === null
      ? this.daycareOperationsService.getReceptionGroomingAppointment(this.appointmentId)
      : this.daycareOperationsService.getReceptionGroomerAgendaAppointment(
        this.agendaGroomerId,
        this.appointmentId
      );
    request.subscribe({
      next: (appointment: GroomingAppointmentDetail) => {
        this.appointment = appointment;
        this.title.setTitle(`Cita · ${appointment.dogName}`);
        this.isLoading = false;
      },
      error: (error: HttpErrorResponse) => this.handleLoadError(error)
    });
  }

  statusLabel(status: GroomingAppointmentStatus): string {
    return getGroomingAppointmentStatusIndicator(status).label;
  }

  originLabel(origin: GroomingRequestOrigin): string {
    return origin === 'B2B' ? 'Guardería cliente' : 'Cita interna';
  }

  formatLongDate(value: string, includeYear: boolean = true, capitalizeFirst: boolean = false): string {
    return formatSpanishLongDate(value, includeYear, capitalizeFirst);
  }

  formatTimeForDisplay(value: string): string {
    const minutes: number = this.timeToMinutes(value);
    return `${Math.floor(minutes / 60)}:${String(minutes % 60).padStart(2, '0')}`;
  }

  formatDuration(durationMinutes: number): string {
    const hours: number = Math.floor(durationMinutes / 60);
    const minutes: number = durationMinutes % 60;
    if (hours === 0) {
      return `${minutes} min`;
    }
    return minutes === 0 ? `${hours} h` : `${hours} h ${minutes} min`;
  }

  formatShortDate(value: string): string {
    const formatted: string = new Intl.DateTimeFormat('es-ES', {
      weekday: 'short',
      day: 'numeric',
      month: 'short',
      timeZone: 'UTC'
    }).format(new Date(`${value}T12:00:00Z`));
    return formatted.replace(',', '');
  }

  openAssignmentPanel(): void {
    if (!this.canAssign || this.appointment === null) {
      return;
    }
    this.openPanel('ASSIGN');
  }

  openReschedulePanel(): void {
    if (!this.canManageAppointments || this.appointment === null) {
      return;
    }
    this.openPanel('RESCHEDULE');
  }

  closePanel(): void {
    this.activePanel = null;
    this.selectedSlot = null;
    this.preferredTime = null;
    this.preferredGroomerId = null;
    this.agendas = [];
    this.groomers = [];
    this.agendaError = '';
    this.assignmentError = '';
    this.agendaSubscription?.unsubscribe();
  }

  onAgendaDateChange(date: string): void {
    if (!this.isValidDate(date) || date < this.todayDate || this.isLoadingAgendas) {
      return;
    }
    this.agendaDate = date;
    this.selectedSlot = null;
    this.preferredTime = null;
    this.preferredGroomerId = null;
    this.loadAgendas();
  }

  loadAgendas(): void {
    if (!this.agendaDate || this.activePanel === null) {
      return;
    }
    this.agendaSubscription?.unsubscribe();
    this.agendaError = '';
    this.isLoadingAgendas = true;
    this.agendas = [];
    if (this.groomers.length === 0) {
      this.isLoadingAgendas = false;
      return;
    }
    this.agendaSubscription = forkJoin(this.groomers.map((groomer: GroomerOption) =>
      this.daycareOperationsService.getReceptionGroomerAgenda(groomer.id, this.agendaDate)
    )).subscribe({
      next: (agendas: GroomerAgenda[]) => {
        this.agendas = agendas;
        this.isLoadingAgendas = false;
      },
      error: (error: HttpErrorResponse) => this.handleAgendaError(error)
    });
  }

  onSlotSelected(selection: GroomingAgendaSelection): void {
    this.selectedSlot = selection;
    this.preferredTime = null;
    this.preferredGroomerId = null;
    this.assignmentError = '';
  }

  selectLocation(location: GroomingAppointmentLocation): void {
    this.selectedLocation = location;
  }

  confirmPanelAction(): void {
    if (!this.canConfirmPanel || this.appointment === null || this.selectedSlot === null) {
      return;
    }
    if (this.activePanel === 'ASSIGN') {
      this.confirmAssignment();
    } else if (this.activePanel === 'RESCHEDULE') {
      this.confirmReschedule();
    }
  }

  openCancellationDialog(): void {
    if (!this.canManageAppointments || this.cancellationDialog === undefined) {
      return;
    }
    this.cancellationReason = '';
    this.cancellationError = '';
    this.cancellationDialog.nativeElement.showModal();
  }

  closeCancellationDialog(): void {
    this.cancellationDialog?.nativeElement.close();
    this.cancellationReason = '';
    this.cancellationError = '';
  }

  submitCancellation(): void {
    if (!this.canManageAppointments || this.appointment === null
        || this.isCancelling || this.isRescheduling || this.isAssigning) {
      return;
    }
    const reason: string = this.cancellationReason.trim();
    if (reason.length === 0 || reason.length > 2000) {
      this.cancellationError = 'Indica un motivo de cancelación de hasta 2000 caracteres.';
      return;
    }
    const request: CancelGroomingAppointmentRequest = { reason };
    this.isCancelling = true;
    this.cancellationError = '';
    this.daycareOperationsService.cancelReceptionGroomingAppointment(this.appointment.id, request).subscribe({
      next: (appointment: GroomingAppointmentDetail) => {
        this.appointment = appointment;
        this.isCancelling = false;
        this.closeCancellationDialog();
        this.showSuccess('Cita cancelada correctamente.');
      },
      error: (error: HttpErrorResponse) => this.handleMutationError(error, 'cancel')
    });
  }

  backToList(): void {
    if (this.agendaGroomerId !== null && this.agendaDateContext !== null) {
      this.router.navigate(['/agenda-peluqueros'], {
        queryParams: {
          groomerId: this.agendaGroomerId,
          date: this.agendaDateContext,
          returnTo: this.agendaReturnTo,
          sourceAppointmentId: this.sourceAppointmentId,
          sourceRequestId: this.sourceRequestId
        }
      });
      return;
    }
    this.router.navigate(['/citas-peluqueria']);
  }

  private openPanel(panel: Exclude<ActiveAppointmentPanel, null>): void {
    if (this.appointment === null) {
      return;
    }
    this.activePanel = panel;
    this.selectedSlot = null;
    this.assignmentError = '';
    this.agendaError = '';
    this.selectedLocation = this.appointment.location ?? '';
    const currentDate: string = this.appointment.date >= this.todayDate
      ? this.appointment.date
      : this.todayDate;
    this.agendaDate = currentDate;
    this.preferredTime = currentDate === this.appointment.date
      ? this.appointment.time.slice(0, 5)
      : null;
    this.preferredGroomerId = this.appointment.groomerId;
    this.isLoadingAgendas = true;
    this.daycareOperationsService.getReceptionGroomers().subscribe({
      next: (groomers: GroomerOption[]) => {
        if (this.activePanel !== panel) {
          return;
        }
        this.groomers = groomers;
        this.loadAgendas();
      },
      error: (error: HttpErrorResponse) => this.handleAgendaError(error)
    });
  }

  private confirmAssignment(): void {
    if (this.appointment === null || this.selectedSlot === null
        || this.appointment.status !== 'PENDIENTE_ASIGNACION'
        || this.selectedLocation === '' || this.isAssigning) {
      return;
    }
    const request: AssignGroomingAppointmentRequest = {
      groomerId: this.selectedSlot.groomerId,
      location: this.selectedLocation,
      date: this.agendaDate,
      time: this.selectedSlot.time
    };
    this.isAssigning = true;
    this.assignmentError = '';
    this.daycareOperationsService.assignReceptionGroomingAppointment(this.appointment.id, request).subscribe({
      next: (appointment: GroomingAppointmentDetail) => {
        this.appointment = appointment;
        this.isAssigning = false;
        const groomerName: string = appointment.groomerName ?? this.selectedGroomerName;
        this.closePanel();
        this.showSuccess(
          `Cita confirmada con ${groomerName} el ${this.formatLongDate(appointment.date, false)} ` +
          `a las ${this.formatTimeForDisplay(appointment.time)}.`
        );
      },
      error: (error: HttpErrorResponse) => this.handleAssignmentError(error)
    });
  }

  private confirmReschedule(): void {
    if (this.appointment === null || this.selectedSlot === null
        || !this.isManageableStatus(this.appointment.status) || this.isRescheduling) {
      return;
    }
    const request: RescheduleGroomingAppointmentRequest = {
      date: this.agendaDate,
      time: this.selectedSlot.time
    };
    this.isRescheduling = true;
    this.assignmentError = '';
    this.daycareOperationsService.rescheduleReceptionGroomingAppointment(this.appointment.id, request).subscribe({
      next: (appointment: GroomingAppointmentDetail) => {
        this.appointment = appointment;
        this.isRescheduling = false;
        this.closePanel();
        this.showSuccess(
          `Cita reprogramada al ${this.formatLongDate(appointment.date, false)} ` +
          `a las ${this.formatTimeForDisplay(appointment.time)}.`
        );
      },
      error: (error: HttpErrorResponse) => this.handleMutationError(error, 'reschedule')
    });
  }

  private showSuccess(message: string): void {
    this.clearSuccessTimeout();
    this.successMessage = message;
    this.successTimeout = window.setTimeout(() => {
      this.successMessage = '';
      this.successTimeout = null;
    }, 6000);
  }

  dismissSuccess(): void {
    this.clearSuccessTimeout();
    this.successMessage = '';
  }

  private clearSuccessTimeout(): void {
    if (this.successTimeout !== null) {
      window.clearTimeout(this.successTimeout);
      this.successTimeout = null;
    }
  }

  private readNavigationNotice(): void {
    const state: unknown = window.history.state;
    if (typeof state !== 'object' || state === null || !('groomingSuccessMessage' in state)) {
      return;
    }
    const message: unknown = (state as Record<string, unknown>)['groomingSuccessMessage'];
    if (typeof message === 'string' && message.trim()) {
      this.showSuccess(message);
      window.history.replaceState({ ...(state as Record<string, unknown>), groomingSuccessMessage: null }, '');
    }
  }

  private handleLoadError(error: HttpErrorResponse): void {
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
      ? 'No se encontró la cita indicada.'
      : 'No se pudo cargar el detalle. Comprueba la conexión e inténtalo de nuevo.';
  }

  private handleAgendaError(error: HttpErrorResponse): void {
    this.isLoadingAgendas = false;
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
    this.agendaError = error.status === 404
      ? 'Uno de los peluqueros o su agenda ya no está disponible.'
      : 'No se pudo cargar la agenda de peluqueros.';
  }

  private handleAssignmentError(error: HttpErrorResponse): void {
    this.isAssigning = false;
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
    if (error.status === 409) {
      const code: string = this.readErrorField(error, 'code');
      if (code === 'GROOMING_SLOT_UNAVAILABLE' || code === 'GROOMING_SLOT_BLOCKED') {
        this.assignmentError = this.readErrorField(error, 'message')
          || 'Ese hueco ya no está disponible. Elige otro hueco de la agenda.';
        this.selectedSlot = null;
        this.loadAgendas();
      } else {
        this.assignmentError = 'La cita ya no está pendiente de asignación. Se actualizará su estado actual.';
        this.loadAppointment();
        this.closePanel();
      }
      return;
    }
    this.assignmentError = error.status === 404
      ? 'La cita o el peluquero ya no están disponibles en este centro.'
      : 'No se pudo asignar la cita. Comprueba los datos e inténtalo de nuevo.';
  }

  private handleMutationError(error: HttpErrorResponse, operation: 'reschedule' | 'cancel'): void {
    this.isRescheduling = false;
    this.isCancelling = false;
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
    if (error.status === 409) {
      const code: string = this.readErrorField(error, 'code');
      if (operation === 'reschedule' && code === 'GROOMING_SLOT_BLOCKED') {
        this.assignmentError = this.readErrorField(error, 'message')
          || 'Ese horario ya no está disponible. Elige otro hueco de la agenda.';
        this.selectedSlot = null;
        this.loadAgendas();
        return;
      }
      this.assignmentError = 'La cita ya no se puede modificar. Se actualizará su estado actual.';
      this.loadAppointment();
      this.closePanel();
      if (operation === 'cancel') {
        this.closeCancellationDialog();
      }
      return;
    }
    const message: string = error.status === 404
      ? 'La cita no está disponible en este centro.'
      : operation === 'reschedule'
        ? 'No se pudo reprogramar la cita. Comprueba los datos e inténtalo de nuevo.'
        : 'No se pudo cancelar la cita. Comprueba el motivo e inténtalo de nuevo.';
    if (operation === 'cancel') {
      this.cancellationError = message;
    } else {
      this.assignmentError = message;
    }
  }

  private readErrorField(error: HttpErrorResponse, field: string): string {
    const body: unknown = error.error;
    if (typeof body !== 'object' || body === null || !(field in body)) {
      return '';
    }
    const value: unknown = (body as Record<string, unknown>)[field];
    return typeof value === 'string' ? value : '';
  }

  private isManageableStatus(status: GroomingAppointmentStatus): boolean {
    return status === 'PENDIENTE_ASIGNACION' || status === 'SOLICITADA' || status === 'CONFIRMADA';
  }

  private timeToMinutes(value: string): number {
    const match: RegExpMatchArray | null = /^([01]\d|2[0-3]):([0-5]\d)/.exec(value);
    return match === null ? 0 : Number(match[1]) * 60 + Number(match[2]);
  }

  private formatTime(totalMinutes: number): string {
    const hours: string = String(Math.floor(totalMinutes / 60)).padStart(2, '0');
    const minutes: string = String(totalMinutes % 60).padStart(2, '0');
    return `${hours}:${minutes}`;
  }

  private isValidDate(value: string): boolean {
    if (!/^\d{4}-\d{2}-\d{2}$/.test(value)) {
      return false;
    }
    const parsed: Date = new Date(`${value}T00:00:00Z`);
    return !Number.isNaN(parsed.getTime()) && parsed.toISOString().slice(0, 10) === value;
  }

  private localDate(date: Date): string {
    const offset: number = date.getTimezoneOffset() * 60_000;
    return new Date(date.getTime() - offset).toISOString().slice(0, 10);
  }

  private readId(value: string | null): number | null {
    if (value === null || !/^\d+$/.test(value)) {
      return null;
    }
    const parsed: number = Number(value);
    return Number.isSafeInteger(parsed) && parsed >= 0 ? parsed : null;
  }
}
