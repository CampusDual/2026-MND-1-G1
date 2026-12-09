import { CommonModule } from '@angular/common';
import { HttpErrorResponse } from '@angular/common/http';
import { Component, OnInit } from '@angular/core';
import { FormsModule } from '@angular/forms';
import { Title } from '@angular/platform-browser';
import { ActivatedRoute, Router, RouterLink } from '@angular/router';
import {
  LucideClock,
  LucideDynamicIcon,
  LucideIconData,
  LucideScissors
} from '@lucide/angular';
import { forkJoin } from 'rxjs';
import { AuthService } from '../core/auth.service';
import { DaycareOperationsService } from '../core/daycare-operations.service';
import { GROOMING_HOURS } from '../core/grooming-config';
import { getSharedDogPhotoUrl } from '../core/dog-photo.util';
import {
  AssignGroomingAppointmentRequest,
  GroomerAgenda,
  GroomerOption,
  GroomingAppointment,
  GroomingAppointmentLocation,
  GroomingAppointmentDetail,
  GroomingRequestDetail,
  GroomingServiceOption
} from '../core/operational.models';
import { DogAvatarComponent } from '../shared/dog-avatar.component';

interface GroomingSlotSelection {
  groomerId: number;
  time: string;
}

/**
 * Integra la selección de peluquero, hueco y modalidad al aceptar solicitudes B2B.
 */
@Component({
  selector: 'app-grooming-request-accept',
  standalone: true,
  imports: [CommonModule, FormsModule, RouterLink, LucideDynamicIcon, DogAvatarComponent],
  templateUrl: './grooming-request-accept.component.html',
  styleUrl: './grooming-request-accept.component.scss'
})
export class GroomingRequestAcceptComponent implements OnInit {
  readonly clockIcon: LucideIconData = LucideClock.icon;
  readonly scissorsIcon: LucideIconData = LucideScissors.icon;
  readonly groomingHours = GROOMING_HOURS;
  readonly openingMinutes: number = this.timeToMinutes(GROOMING_HOURS.start);
  readonly closingMinutes: number = this.timeToMinutes(GROOMING_HOURS.end);
  readonly timelineHeight: number = this.closingMinutes - this.openingMinutes;

  request: GroomingRequestDetail | null = null;
  services: GroomingServiceOption[] = [];
  groomers: GroomerOption[] = [];
  agendas: GroomerAgenda[] = [];
  date: string = '';
  selectedGroomerId: number | null = null;
  selectedSlot: GroomingSlotSelection | null = null;
  selectedLocation: GroomingAppointmentLocation | '' = '';
  appointmentNotes: string = '';
  showAppointmentNotes: boolean = false;
  suggestedGroomerId: number | null = null;
  createdAppointmentId: number | null = null;
  isLoading: boolean = true;
  isLoadingAgenda: boolean = false;
  isSubmitting: boolean = false;
  hasAccessError: boolean = false;
  errorMessage: string = '';
  agendaErrorMessage: string = '';
  saveError: string = '';
  assignmentWarning: string = '';
  requestId: number | null = null;
  private readonly unavailableSlots: Set<string> = new Set<string>();

  constructor(
    private readonly authService: AuthService,
    private readonly operations: DaycareOperationsService,
    private readonly route: ActivatedRoute,
    private readonly router: Router,
    private readonly title: Title
  ) {}

  ngOnInit(): void {
    this.requestId = this.readId(this.route.snapshot.paramMap.get('id'));
    if (this.requestId === null) {
      this.isLoading = false;
      this.errorMessage = 'El identificador de solicitud no es válido.';
      return;
    }
    this.loadRequest();
  }

  get todayDate(): string {
    return this.localDate(new Date());
  }

  get requestDurationMinutes(): number | null {
    if (this.request === null || this.request.serviceNames.length === 0) {
      return null;
    }
    let total: number = 0;
    for (const serviceName of this.request.serviceNames) {
      const service: GroomingServiceOption | undefined = this.services.find(
        (option: GroomingServiceOption) => option.name === serviceName
      );
      if (service === undefined || !Number.isSafeInteger(service.durationMinutes)
          || service.durationMinutes <= 0) {
        return null;
      }
      total += service.durationMinutes;
    }
    return total;
  }

  get timeMarkers(): number[] {
    const markers: number[] = [];
    for (let minute: number = this.openingMinutes; minute <= this.closingMinutes; minute += GROOMING_HOURS.stepMinutes) {
      markers.push(minute);
    }
    return markers;
  }

  get selectedGroomerName(): string {
    return this.groomers.find((groomer: GroomerOption) => groomer.id === this.selectedSlot?.groomerId)?.name
      ?? 'Peluquero';
  }

  get suggestedGroomerName(): string {
    return this.groomers.find((groomer: GroomerOption) => groomer.id === this.suggestedGroomerId)?.name
      ?? 'El peluquero seleccionado';
  }

  get selectedSlotEnd(): string {
    if (this.selectedSlot === null || this.requestDurationMinutes === null) {
      return '';
    }
    const start: number = this.timeToMinutes(this.selectedSlot.time);
    return this.formatTime(start + this.requestDurationMinutes);
  }

  get canConfirm(): boolean {
    return this.selectedSlot !== null
      && this.selectedLocation !== ''
      && this.request !== null
      && (this.request.status === 'SOLICITADA' || this.createdAppointmentId !== null)
      && this.requestDurationMinutes !== null
      && this.appointmentNotes.length <= 2000
      && !this.isSubmitting;
  }

  get selectedDateLabel(): string {
    return this.formatLongDate(this.date, true);
  }

  get selectedDateIsToday(): boolean {
    return this.date === this.todayDate;
  }

  dogPhotoUrl(dogId: number): string {
    return getSharedDogPhotoUrl(dogId);
  }

  loadRequest(): void {
    if (this.requestId === null) {
      return;
    }
    this.isLoading = true;
    this.hasAccessError = false;
    this.errorMessage = '';
    forkJoin({
      request: this.operations.getReceptionGroomingRequest(this.requestId),
      services: this.operations.getReceptionGroomingServices(),
      groomers: this.operations.getReceptionGroomers()
    }).subscribe({
      next: ({ request, services, groomers }) => {
        this.request = request;
        this.services = services;
        this.groomers = groomers;
        this.title.setTitle(`Aceptar solicitud · ${request.dogName}`);
        if (request.origin !== 'B2B' || request.status !== 'SOLICITADA') {
          this.errorMessage = 'La solicitud ya no está pendiente o no pertenece a una guardería cliente.';
          this.isLoading = false;
          return;
        }
        if (this.requestDurationMinutes === null) {
          this.errorMessage = 'No se pudo determinar la duración de todos los servicios. Actualiza los datos antes de continuar.';
          this.isLoading = false;
          return;
        }
        const proposedDate: string = this.isValidDate(request.requestedDate)
          && request.requestedDate >= this.todayDate
          ? request.requestedDate
          : this.todayDate;
        this.date = proposedDate;
        this.selectedGroomerId = groomers[0]?.id ?? null;
        this.isLoading = false;
        this.loadAgendas(request.requestedDate === proposedDate);
      },
      error: (error: HttpErrorResponse) => this.handleLoadError(error)
    });
  }

  retry(): void {
    this.loadRequest();
  }

  loadAgendas(checkProposedTime: boolean = false): void {
    this.agendaErrorMessage = '';
    this.agendas = [];
    this.isLoadingAgenda = true;
    if (this.groomers.length === 0) {
      this.isLoadingAgenda = false;
      return;
    }
    forkJoin(this.groomers.map((groomer: GroomerOption) =>
      this.operations.getReceptionGroomerAgenda(groomer.id, this.date)
    )).subscribe({
      next: (agendas: GroomerAgenda[]) => {
        this.agendas = agendas;
        this.isLoadingAgenda = false;
        if (checkProposedTime && this.request?.requestedTime) {
          const proposedTime: string = this.request.requestedTime.slice(0, 5);
          const availableGroomer: GroomerOption | undefined = this.groomers.find(
            (groomer: GroomerOption) => this.availableSlots(groomer.id).includes(proposedTime)
          );
          this.suggestedGroomerId = availableGroomer?.id ?? null;
        } else {
          this.suggestedGroomerId = null;
        }
      },
      error: (error: HttpErrorResponse) => this.handleAgendaError(error)
    });
  }

  changeDate(value: string): void {
    if (!this.isValidDate(value) || value < this.todayDate) {
      return;
    }
    this.date = value;
    this.selectedSlot = null;
    this.suggestedGroomerId = null;
    this.loadAgendas();
  }

  changeDay(dayOffset: number): void {
    const date: Date = new Date(`${this.date}T12:00:00Z`);
    date.setUTCDate(date.getUTCDate() + dayOffset);
    const nextDate: string = date.toISOString().slice(0, 10);
    if (nextDate >= this.todayDate) {
      this.changeDate(nextDate);
    }
  }

  selectSuggestedTime(): void {
    if (this.suggestedGroomerId === null || this.request?.requestedTime === null
        || this.request?.requestedTime === undefined) {
      return;
    }
    this.selectSlot(this.suggestedGroomerId, this.request.requestedTime.slice(0, 5));
  }

  selectSlot(groomerId: number, time: string): void {
    if (!this.availableSlots(groomerId).includes(time)) {
      return;
    }
    this.selectedGroomerId = groomerId;
    this.selectedSlot = { groomerId, time };
    this.saveError = '';
    if (this.createdAppointmentId === null) {
      this.assignmentWarning = '';
    }
  }

  availableSlots(groomerId: number): string[] {
    const duration: number | null = this.requestDurationMinutes;
    const agenda: GroomerAgenda | undefined = this.agendas.find(
      (item: GroomerAgenda) => item.groomerId === groomerId && item.date === this.date
    );
    if (duration === null || agenda === undefined || this.isLoadingAgenda) {
      return [];
    }
    const slots: string[] = [];
    const now: Date = new Date();
    const currentMinutes: number = now.getHours() * 60 + now.getMinutes();
    for (let minute: number = this.openingMinutes; minute + duration <= this.closingMinutes;
         minute += GROOMING_HOURS.stepMinutes) {
      if (this.selectedDateIsToday && minute <= currentMinutes) {
        continue;
      }
      if (!this.unavailableSlots.has(this.slotKey(groomerId, this.formatTime(minute)))
          && !this.overlapsAppointment(minute, minute + duration, agenda.appointments)) {
        slots.push(this.formatTime(minute));
      }
    }
    return slots;
  }

  appointmentsFor(groomerId: number): GroomingAppointment[] {
    return (this.agendas.find((agenda: GroomerAgenda) =>
      agenda.groomerId === groomerId && agenda.date === this.date)?.appointments ?? [])
      .filter((appointment: GroomingAppointment) => {
        const start: number | null = this.parseTimeMinutes(appointment.time);
        if (start === null || !Number.isSafeInteger(appointment.durationMinutes)
            || appointment.durationMinutes <= 0) {
          return true;
        }
        return start < this.closingMinutes && start + appointment.durationMinutes > this.openingMinutes;
      });
  }

  appointmentTop(appointment: GroomingAppointment): number {
    const start: number | null = this.parseTimeMinutes(appointment.time);
    return start === null ? 0 : Math.max(0, start - this.openingMinutes);
  }

  appointmentHeight(appointment: GroomingAppointment): number {
    const start: number | null = this.parseTimeMinutes(appointment.time);
    if (start === null || !Number.isSafeInteger(appointment.durationMinutes) || appointment.durationMinutes <= 0) {
      return GROOMING_HOURS.stepMinutes;
    }
    const clippedStart: number = Math.max(start, this.openingMinutes);
    const clippedEnd: number = Math.min(start + appointment.durationMinutes, this.closingMinutes);
    return Math.max(24, clippedEnd - clippedStart);
  }

  formatSlotRange(time: string): string {
    const start: number = this.timeToMinutes(time);
    const duration: number = this.requestDurationMinutes ?? 0;
    return `${this.formatTime(start)}–${this.formatTime(start + duration)}`;
  }

  formatDuration(durationMinutes: number | null): string {
    if (durationMinutes === null || durationMinutes <= 0) {
      return 'Duración no disponible';
    }
    const hours: number = Math.floor(durationMinutes / 60);
    const minutes: number = durationMinutes % 60;
    if (hours === 0) {
      return `${minutes} min`;
    }
    return minutes === 0 ? `${hours} h` : `${hours} h ${minutes} min`;
  }

  slotAriaLabel(groomer: GroomerOption, time: string): string {
    return `${groomer.name}, ${this.formatLongDate(this.date, false)}, de ${this.formatTimeForDisplay(time)} a ${this.formatTimeForDisplay(this.timeToMinutes(time) + (this.requestDurationMinutes ?? 0))}, libre`;
  }

  isSelectedSlot(groomerId: number, time: string): boolean {
    return this.selectedSlot?.groomerId === groomerId && this.selectedSlot.time === time;
  }

  confirmAppointment(): void {
    if (!this.canConfirm || this.request === null || this.selectedSlot === null) {
      return;
    }
    this.saveError = '';
    if (this.createdAppointmentId !== null) {
      this.assignCreatedAppointment(this.createdAppointmentId);
      return;
    }
    if (this.requestId === null) {
      this.saveError = 'No se encontró la solicitud que se va a aceptar.';
      return;
    }
    this.isSubmitting = true;
    this.operations.createReceptionGroomingAppointmentFromRequest(this.requestId, {
      date: this.date,
      time: this.selectedSlot.time,
      notes: this.appointmentNotes.trim() || null
    }).subscribe({
      next: (appointment: GroomingAppointmentDetail) => {
        this.createdAppointmentId = appointment.id;
        if (this.request !== null) {
          this.request = { ...this.request, status: 'CONFIRMADA' };
        }
        this.assignCreatedAppointment(appointment.id);
      },
      error: (error: HttpErrorResponse) => {
        this.isSubmitting = false;
        this.saveError = this.readBackendMessage(error)
          || 'No se pudo crear la cita. La selección se mantiene para que puedas intentarlo de nuevo.';
      }
    });
  }

  cancel(): void {
    if (!this.isSubmitting && this.requestId !== null) {
      this.router.navigate(['/solicitudes-peluqueria', this.requestId]);
    }
  }

  private assignCreatedAppointment(appointmentId: number): void {
    if (this.selectedSlot === null || this.selectedLocation === '') {
      this.isSubmitting = false;
      return;
    }
    const request: AssignGroomingAppointmentRequest = {
      groomerId: this.selectedSlot.groomerId,
      location: this.selectedLocation,
      date: this.date,
      time: this.selectedSlot.time
    };
    this.operations.assignReceptionGroomingAppointment(appointmentId, request).subscribe({
      next: (appointment: GroomingAppointmentDetail) => {
        this.isSubmitting = false;
        const groomerName: string = this.groomers.find(
          (groomer: GroomerOption) => groomer.id === request.groomerId
        )?.name ?? appointment.groomerName ?? 'el peluquero seleccionado';
        const confirmation: string = `Cita confirmada con ${groomerName} el ${this.formatLongDate(request.date, false)} a ${this.formatTimeForDisplay(request.time)}.`;
        this.router.navigate(['/citas-peluqueria', appointment.id], {
          state: { groomingSuccessMessage: confirmation }
        });
      },
      error: (error: HttpErrorResponse) => {
        this.isSubmitting = false;
        this.assignmentWarning = 'La cita se ha creado pero no se ha podido asignar el peluquero.';
        const backendMessage: string = this.readBackendMessage(error);
        this.saveError = backendMessage || 'Revisa la agenda y vuelve a elegir un hueco. No se creará otra cita.';
        const backendCode: string = this.readBackendCode(error);
        if (backendCode === 'GROOMING_SLOT_UNAVAILABLE' || backendCode === 'GROOMING_SLOT_BLOCKED') {
          if (this.selectedSlot !== null) {
            this.unavailableSlots.add(this.slotKey(this.selectedSlot.groomerId, this.selectedSlot.time));
          }
          this.selectedSlot = null;
          this.loadAgendas();
        } else if (backendCode === 'GROOMING_APPOINTMENT_NOT_PENDING') {
          this.selectedSlot = null;
        }
      }
    });
  }

  private overlapsAppointment(
    proposedStart: number,
    proposedEnd: number,
    appointments: GroomingAppointment[]
  ): boolean {
    return appointments.some((appointment: GroomingAppointment) => {
      if (appointment.status === 'CANCELADA') {
        return false;
      }
      const existingStart: number | null = this.parseTimeMinutes(appointment.time);
      if (existingStart === null || !Number.isSafeInteger(appointment.durationMinutes)
          || appointment.durationMinutes <= 0) {
        return true;
      }
      const existingEnd: number = existingStart + appointment.durationMinutes;
      return proposedStart < existingEnd && proposedEnd > existingStart;
    });
  }

  private handleLoadError(error: HttpErrorResponse, fallback: string = 'No se pudieron cargar los datos de la solicitud.'): void {
    this.isLoading = false;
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
      ? 'La solicitud o sus datos ya no están disponibles en este centro.'
      : fallback;
  }

  private handleAgendaError(error: HttpErrorResponse): void {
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
    this.agendaErrorMessage = error.status === 404
      ? 'Uno de los peluqueros o su agenda ya no está disponible.'
      : 'No se pudo cargar la agenda de peluqueros.';
  }

  private readBackendMessage(error: HttpErrorResponse): string {
    const body: unknown = error.error;
    if (typeof body !== 'object' || body === null || !('message' in body)) {
      return '';
    }
    const message: unknown = (body as Record<string, unknown>)['message'];
    return typeof message === 'string' ? message : '';
  }

  private readBackendCode(error: HttpErrorResponse): string {
    const body: unknown = error.error;
    if (typeof body !== 'object' || body === null || !('code' in body)) {
      return '';
    }
    const code: unknown = (body as Record<string, unknown>)['code'];
    return typeof code === 'string' ? code : '';
  }

  private slotKey(groomerId: number, time: string): string {
    return `${this.date}|${groomerId}|${time}`;
  }

  private readId(value: string | null): number | null {
    if (value === null || !/^\d+$/.test(value)) {
      return null;
    }
    const id: number = Number(value);
    return Number.isSafeInteger(id) && id > 0 ? id : null;
  }

  private isValidDate(value: string): boolean {
    if (!/^\d{4}-\d{2}-\d{2}$/.test(value)) {
      return false;
    }
    const parsed: Date = new Date(`${value}T00:00:00Z`);
    return !Number.isNaN(parsed.getTime()) && parsed.toISOString().slice(0, 10) === value;
  }

  private parseTimeMinutes(value: string): number | null {
    const match: RegExpMatchArray | null = /^([01]\d|2[0-3]):([0-5]\d)(?::[0-5]\d(?:\.\d+)?)?$/.exec(value);
    return match === null ? null : Number(match[1]) * 60 + Number(match[2]);
  }

  timeToMinutes(value: string): number {
    const parsed: number | null = this.parseTimeMinutes(value);
    return parsed ?? 0;
  }

  private formatTime(totalMinutes: number): string {
    const hours: string = String(Math.floor(totalMinutes / 60)).padStart(2, '0');
    const minutes: string = String(totalMinutes % 60).padStart(2, '0');
    return `${hours}:${minutes}`;
  }

  formatTimeForDisplay(value: string | number): string {
    const totalMinutes: number = typeof value === 'string' ? this.timeToMinutes(value) : value;
    return `${Math.floor(totalMinutes / 60)}:${String(totalMinutes % 60).padStart(2, '0')}`;
  }

  formatLongDate(value: string, includeYear: boolean): string {
    const options: Intl.DateTimeFormatOptions = {
      weekday: 'long',
      day: 'numeric',
      month: 'long',
      timeZone: 'UTC'
    };
    if (includeYear) {
      options.year = 'numeric';
    }
    return new Intl.DateTimeFormat('es-ES', options)
      .format(new Date(`${value}T12:00:00Z`));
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

  private localDate(date: Date): string {
    const offset: number = date.getTimezoneOffset() * 60_000;
    return new Date(date.getTime() - offset).toISOString().slice(0, 10);
  }
}
