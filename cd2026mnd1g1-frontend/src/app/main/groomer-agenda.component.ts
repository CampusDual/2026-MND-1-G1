import { CommonModule } from '@angular/common';
import { HttpErrorResponse } from '@angular/common/http';
import { Component, OnInit } from '@angular/core';
import { FormsModule } from '@angular/forms';
import { ActivatedRoute, Params, Router, RouterLink } from '@angular/router';
import { LucideBuilding2, LucideCalendar, LucideClock, LucideDynamicIcon, LucideScissors, LucideUserRound } from '@lucide/angular';
import { AuthService } from '../core/auth.service';
import { DaycareOperationsService } from '../core/daycare-operations.service';
import { getSharedDogPhotoUrl } from '../core/dog-photo.util';
import { GROOMING_HOURS } from '../core/grooming-config';
import { DogCardComponent } from '../shared/dog-card.component';
import { getDogCardLocationIndicator } from '../shared/dog-card-location.config';
import { DogCardOriginIndicator, getDogCardOriginIndicator } from '../shared/dog-card-origin.config';
import { GroomingAppointmentStatusIndicator, getGroomingAppointmentStatusIndicator } from './grooming-appointment-presentation.config';
import {
  GroomerAgenda,
  GroomerOption,
  GroomingAppointment,
  GroomingAppointmentStatus,
  GroomingRequestOrigin
} from '../core/operational.models';

/**
 * Consulta de solo lectura de citas asignadas a peluqueros del centro.
 */
@Component({
  selector: 'app-groomer-agenda',
  standalone: true,
  imports: [CommonModule, FormsModule, RouterLink, LucideDynamicIcon, DogCardComponent],
  templateUrl: './groomer-agenda.component.html',
  styleUrl: './groomer-agenda.component.scss'
})
export class GroomerAgendaComponent implements OnInit {
  readonly groomingHours = GROOMING_HOURS;
  readonly scissorsIcon = LucideScissors.icon;
  readonly calendarIcon = LucideCalendar.icon;
  readonly clockIcon = LucideClock.icon;
  readonly userIcon = LucideUserRound.icon;
  readonly daycareIcon = LucideBuilding2.icon;

  groomers: GroomerOption[] = [];
  selectedGroomerId: number | null = null;
  date: string = '';
  selectedTime: string = '';
  agenda: GroomerAgenda | null = null;
  isLoadingGroomers: boolean = true;
  isLoadingAgenda: boolean = false;
  hasAccessError: boolean = false;
  errorMessage: string = '';
  private returnTo: 'create' | 'create-request' | 'appointment' | 'assignment' | 'reschedule' | 'list' = 'list';
  private sourceAppointmentId: number | null = null;
  private sourceRequestId: number | null = null;
  private selectionDurationMinutes: number | null = null;

  constructor(
    private readonly authService: AuthService,
    private readonly daycareOperationsService: DaycareOperationsService,
    private readonly route: ActivatedRoute,
    private readonly router: Router
  ) {}

  ngOnInit(): void {
    this.date = this.route.snapshot.queryParamMap.get('date') || this.localDate();
    this.selectedTime = this.readTime(this.route.snapshot.queryParamMap.get('time')) || '';
    this.selectionDurationMinutes = this.readDuration(
      this.route.snapshot.queryParamMap.get('durationMinutes')
    );
    this.returnTo = this.readReturnTo(this.route.snapshot.queryParamMap.get('returnTo'));
    this.sourceAppointmentId = this.readId(this.route.snapshot.queryParamMap.get('sourceAppointmentId'));
    this.sourceRequestId = this.readId(this.route.snapshot.queryParamMap.get('sourceRequestId'));
    const requestedGroomerId: number | null = this.readId(
      this.route.snapshot.queryParamMap.get('groomerId')
    );
    this.loadGroomers(requestedGroomerId);
  }

  get isCreationFlow(): boolean {
    return this.returnTo === 'create' || this.returnTo === 'create-request';
  }

  get selectedDurationMinutes(): number | null {
    return this.selectionDurationMinutes;
  }

  get timelineEntries(): GroomerAgendaTimelineEntry[] {
    if (!this.isAgendaCurrent || this.agenda === null) {
      return [];
    }

    const entries: GroomerAgendaTimelineEntry[] = this.agenda.appointments.map(
      (appointment): AppointmentTimelineEntry => ({
        kind: 'appointment',
        time: appointment.time.slice(0, 5),
        appointment
      })
    );
    for (const time of this.availableTimes()) {
      entries.push({ kind: 'slot', time });
    }
    return entries.sort((first, second) => {
      const timeOrder: number = first.time.localeCompare(second.time);
      if (timeOrder !== 0) {
        return timeOrder;
      }
      if (first.kind === second.kind) {
        return 0;
      }
      return first.kind === 'appointment' ? -1 : 1;
    });
  }

  get isAgendaCurrent(): boolean {
    return this.agenda !== null
      && this.agenda.date === this.date
      && this.agenda.groomerId === this.selectedGroomerId;
  }

  get selectionMessage(): string {
    if (!this.isCreationFlow) {
      return '';
    }
    if (this.selectionDurationMinutes === null) {
      return 'No se pudo determinar la duración del servicio; consulta la agenda, pero selecciona la hora manualmente.';
    }
    if (!this.selectedTime) {
      return `Selecciona un hueco libre de ${this.selectionDurationMinutes} minutos.`;
    }
    if (!this.isTimeAvailable(this.selectedTime)) {
      return `La hora del formulario coincide con una cita ocupada o no cabe en el horario de ${GROOMING_HOURS.start} a ${GROOMING_HOURS.end}. Elige otro hueco.`;
    }
    return `Hora seleccionada: ${this.selectedTime} · ${this.selectionDurationMinutes} min. La cita quedará pendiente de asignación.`;
  }

  get canUseSelectedTime(): boolean {
    return this.isCreationFlow
      && this.agenda !== null
      && this.isAgendaCurrent
      && this.selectedGroomerId !== null
      && (this.returnTo !== 'create-request' || this.sourceRequestId !== null)
      && this.isTimeAvailable(this.selectedTime);
  }

  loadAgenda(): void {
    this.errorMessage = '';
    this.agenda = null;
    if (this.selectedGroomerId === null || !this.isValidDate(this.date)) {
      this.errorMessage = 'Selecciona un peluquero y una fecha válida.';
      return;
    }
    this.isLoadingAgenda = true;
    this.daycareOperationsService.getReceptionGroomerAgenda(this.selectedGroomerId, this.date).subscribe({
      next: (agenda: GroomerAgenda) => {
        this.agenda = agenda;
        this.isLoadingAgenda = false;
      },
      error: (error: HttpErrorResponse) => this.handleError(error, 'No se pudo cargar la agenda.')
    });
  }

  retryGroomers(): void {
    this.loadGroomers(this.selectedGroomerId);
  }

  appointmentQueryParams(): Params {
    return {
      agendaGroomerId: this.selectedGroomerId,
      agendaDate: this.date,
      returnTo: this.returnTo,
      sourceAppointmentId: this.sourceAppointmentId,
      sourceRequestId: this.sourceRequestId
    };
  }

  originIndicator(origin: GroomingRequestOrigin): DogCardOriginIndicator {
    return getDogCardOriginIndicator(origin);
  }

  locationIndicator(location: GroomingAppointment['location']): ReturnType<typeof getDogCardLocationIndicator> {
    return getDogCardLocationIndicator(location);
  }

  statusIndicator(status: GroomingAppointmentStatus): GroomingAppointmentStatusIndicator {
    return getGroomingAppointmentStatusIndicator(status);
  }

  selectTime(time: string): void {
    if (!this.isTimeAvailable(time)) {
      return;
    }
    this.selectedTime = time;
  }

  useSelectedTime(): void {
    if (!this.canUseSelectedTime) {
      return;
    }
    try {
      const storageKey: string = this.returnTo === 'create'
        ? 'reception-grooming-appointment-draft'
        : `reception-grooming-appointment-request-${this.sourceRequestId}`;
      const storedDraft: string | null = sessionStorage.getItem(storageKey);
      if (storedDraft === null) {
        this.errorMessage = 'No se encontró el borrador del formulario. Vuelve al formulario y abre la agenda de nuevo.';
        return;
      }
      const parsedDraft: unknown = JSON.parse(storedDraft);
      if (!this.isRecord(parsedDraft)) {
        this.errorMessage = 'El borrador del formulario no tiene un formato válido.';
        return;
      }
      sessionStorage.setItem(storageKey, JSON.stringify({
        ...parsedDraft,
        date: this.date,
        time: this.selectedTime
      }));
      this.returnToSource();
    } catch {
      this.errorMessage = 'No se pudo conservar la hora seleccionada. Inténtalo de nuevo.';
    }
  }

  endTime(appointment: GroomingAppointment): string {
    const startMinutes: number | null = this.parseTimeMinutes(appointment.time);
    if (startMinutes === null || !Number.isSafeInteger(appointment.durationMinutes)
        || appointment.durationMinutes <= 0) {
      return appointment.time.slice(0, 5);
    }
    return this.formatTime(startMinutes + appointment.durationMinutes);
  }

  dogPhotoUrl(dogId: number): string {
    return getSharedDogPhotoUrl(dogId);
  }

  returnToSource(): void {
    if ((this.returnTo === 'appointment' || this.returnTo === 'assignment' || this.returnTo === 'reschedule')
        && this.sourceAppointmentId !== null) {
      this.router.navigate(['/citas-peluqueria', this.sourceAppointmentId]);
      return;
    }
    if (this.returnTo === 'create') {
      this.router.navigate(['/citas-peluqueria/nueva']);
      return;
    }
    if (this.returnTo === 'create-request' && this.sourceRequestId !== null) {
      this.router.navigate(['/citas-peluqueria/nueva'], {
        queryParams: { solicitudId: this.sourceRequestId }
      });
      return;
    }
    this.router.navigate(['/citas-peluqueria']);
  }

  statusLabel(status: GroomingAppointmentStatus): string {
    const labels: Record<GroomingAppointmentStatus, string> = {
      PENDIENTE_ASIGNACION: 'Pendiente de asignación',
      SOLICITADA: 'Solicitada',
      CONFIRMADA: 'Confirmada · asignada',
      COMPLETADA: 'Completada',
      CANCELADA: 'Cancelada'
    };
    return labels[status];
  }

  originLabel(origin: GroomingRequestOrigin): string {
    return origin === 'B2B' ? 'B2B · Guardería cliente' : 'Guardería interna';
  }

  locationLabel(location: GroomingAppointment['location']): string {
    if (location === null) {
      return 'Sin indicar';
    }
    return location === 'DESPLAZADO' ? 'Servicio desplazado' : 'En las instalaciones';
  }

  formatDate(date: string, time: string): string {
    const formattedDate: string = new Intl.DateTimeFormat('es-ES', {
      weekday: 'long',
      day: 'numeric',
      month: 'long',
      year: 'numeric',
      timeZone: 'UTC'
    }).format(new Date(`${date}T12:00:00Z`));
    return `${formattedDate} · ${time.slice(0, 5)}`;
  }

  logout(): void {
    this.authService.logout();
    this.router.navigate(['/login']);
  }

  private loadGroomers(requestedGroomerId: number | null): void {
    this.isLoadingGroomers = true;
    this.errorMessage = '';
    this.daycareOperationsService.getReceptionGroomers().subscribe({
      next: (groomers: GroomerOption[]) => {
        this.groomers = groomers;
        this.isLoadingGroomers = false;
        this.selectedGroomerId = groomers.some((groomer) => groomer.id === requestedGroomerId)
          ? requestedGroomerId
          : null;
        if (this.selectedGroomerId !== null) {
          this.loadAgenda();
        }
      },
      error: (error: HttpErrorResponse) => this.handleError(error, 'No se pudieron cargar los peluqueros.')
    });
  }

  private handleError(error: HttpErrorResponse, message: string): void {
    this.isLoadingGroomers = false;
    this.isLoadingAgenda = false;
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
      ? 'El peluquero o la cita no están disponibles en este centro.'
      : message;
  }

  private readReturnTo(
    value: string | null
  ): 'create' | 'create-request' | 'appointment' | 'assignment' | 'reschedule' | 'list' {
    if (value === 'create' || value === 'create-request' || value === 'appointment'
        || value === 'assignment' || value === 'reschedule') {
      return value;
    }
    return 'list';
  }

  private readId(value: string | null): number | null {
    if (value === null || !/^\d+$/.test(value)) {
      return null;
    }
    const parsedId: number = Number(value);
    return Number.isSafeInteger(parsedId) && parsedId >= 0 ? parsedId : null;
  }

  private isValidDate(value: string): boolean {
    if (!/^\d{4}-\d{2}-\d{2}$/.test(value)) {
      return false;
    }
    const parsedDate: Date = new Date(`${value}T00:00:00Z`);
    return !Number.isNaN(parsedDate.getTime()) && parsedDate.toISOString().slice(0, 10) === value;
  }

  private localDate(): string {
    const now: Date = new Date();
    const offset: number = now.getTimezoneOffset() * 60_000;
    return new Date(now.getTime() - offset).toISOString().slice(0, 10);
  }

  private availableTimes(): string[] {
    if (!this.isCreationFlow || this.selectedGroomerId === null
        || this.selectionDurationMinutes === null || !this.isAgendaCurrent || this.agenda === null) {
      return [];
    }

    const openingTimeMinutes: number = this.timeToMinutes(GROOMING_HOURS.start);
    const closingTimeMinutes: number = this.timeToMinutes(GROOMING_HOURS.end);
    const times: string[] = [];
    for (let minute: number = openingTimeMinutes;
         minute + this.selectionDurationMinutes <= closingTimeMinutes;
         minute += GROOMING_HOURS.stepMinutes) {
      const time: string = this.formatTime(minute);
      if (this.isTimeAvailable(time)) {
        times.push(time);
      }
    }
    if (this.selectedTime && !times.includes(this.selectedTime)
        && this.isTimeAvailable(this.selectedTime)) {
      times.push(this.selectedTime);
    }
    return times;
  }

  private isTimeAvailable(time: string): boolean {
    if (this.agenda === null || this.selectionDurationMinutes === null) {
      return false;
    }
    const startMinutes: number | null = this.parseTimeMinutes(time);
    if (startMinutes === null
        || startMinutes < this.timeToMinutes(GROOMING_HOURS.start)
        || startMinutes + this.selectionDurationMinutes > this.timeToMinutes(GROOMING_HOURS.end)) {
      return false;
    }
    const endMinutes: number = startMinutes + this.selectionDurationMinutes;
    return !this.agenda.appointments.some((appointment) => {
      if (appointment.status === 'CANCELADA') {
        return false;
      }
      const appointmentStart: number | null = this.parseTimeMinutes(appointment.time);
      if (appointmentStart === null) {
        return true;
      }
      if (!Number.isSafeInteger(appointment.durationMinutes) || appointment.durationMinutes <= 0) {
        return startMinutes < this.timeToMinutes(GROOMING_HOURS.end)
          && endMinutes > appointmentStart;
      }
      if (appointmentStart >= this.timeToMinutes(GROOMING_HOURS.end)) {
        return false;
      }
      const appointmentEnd: number = appointmentStart + appointment.durationMinutes;
      return startMinutes < appointmentEnd && endMinutes > appointmentStart;
    });
  }

  private readTime(value: string | null): string | null {
    if (value === null || !/^([01]\d|2[0-3]):[0-5]\d$/.test(value)) {
      return null;
    }
    return value;
  }

  private readDuration(value: string | null): number | null {
    if (value === null || !/^[1-9]\d*$/.test(value)) {
      return null;
    }
    const duration: number = Number(value);
    return Number.isSafeInteger(duration) ? duration : null;
  }

  private parseTimeMinutes(value: string): number | null {
    const match: RegExpMatchArray | null = /^([01]\d|2[0-3]):([0-5]\d)(?::[0-5]\d(?:\.\d+)?)?$/.exec(value);
    if (match === null) {
      return null;
    }
    return Number(match[1]) * 60 + Number(match[2]);
  }

  private formatTime(totalMinutes: number): string {
    const hours: string = String(Math.floor(totalMinutes / 60)).padStart(2, '0');
    const minutes: string = String(totalMinutes % 60).padStart(2, '0');
    return `${hours}:${minutes}`;
  }

  private timeToMinutes(time: string): number {
    const [hours, minutes] = time.split(':').map(Number);
    return hours * 60 + minutes;
  }

  private isRecord(value: unknown): value is Record<string, unknown> {
    return typeof value === 'object' && value !== null && !Array.isArray(value);
  }
}

interface AppointmentTimelineEntry {
  kind: 'appointment';
  time: string;
  appointment: GroomingAppointment;
}

interface AvailableSlotTimelineEntry {
  kind: 'slot';
  time: string;
}

type GroomerAgendaTimelineEntry = AppointmentTimelineEntry | AvailableSlotTimelineEntry;
