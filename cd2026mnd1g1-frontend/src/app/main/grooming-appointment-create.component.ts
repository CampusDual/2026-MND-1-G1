import { CommonModule } from '@angular/common';
import { HttpErrorResponse } from '@angular/common/http';
import { Component, OnInit } from '@angular/core';
import { FormsModule } from '@angular/forms';
import { ActivatedRoute, Router, RouterLink } from '@angular/router';
import { AuthService } from '../core/auth.service';
import { DaycareOperationsService } from '../core/daycare-operations.service';
import { DateFormatPipe } from '../core/date-format.pipe';
import {
  CreateGroomingAppointmentRequest,
  CreateGroomingAppointmentFromRequest,
  GroomingDogOption,
  GroomingDogOptionPage,
  GroomingRequestDetail,
  GroomingServiceOption
} from '../core/operational.models';
import { getDaycareClientOriginLabel } from '../shared/dog-card-origin.config';

/**
 * Formulario de recepción para crear citas directas o desde solicitudes B2B.
 */
@Component({
  selector: 'app-grooming-appointment-create',
  standalone: true,
  imports: [CommonModule, FormsModule, DateFormatPipe],
  templateUrl: './grooming-appointment-create.component.html',
  styleUrl: './grooming-appointment-create.component.scss'
})
export class GroomingAppointmentCreateComponent implements OnInit {
  private static readonly draftStorageKey: string = 'reception-grooming-appointment-draft';
  private readonly dogPageSize: number = 50;
  private restoredDogOption: GroomingDogOption | null = null;

  dogs: GroomingDogOption[] = [];
  services: GroomingServiceOption[] = [];
  dogSearch: string = '';
  selectedDogId: number | null = null;
  selectedServiceId: number | null = null;
  date: string = '';
  time: string = '';
  notes: string = '';
  dogPage: number = 0;
  dogTotalPages: number = 0;
  isLoadingDogs: boolean = true;
  isLoadingServices: boolean = true;
  isSubmitting: boolean = false;
  hasAccessError: boolean = false;
  dogsError: string = '';
  servicesError: string = '';
  submitError: string = '';
  requestDraft: GroomingRequestDetail | null = null;
  isLoadingRequest: boolean = false;
  invalidRequestParameter: boolean = false;
  requestId: number | null = null;

  daycareClientOriginLabel(): string {
    return getDaycareClientOriginLabel();
  }

  constructor(
    private readonly authService: AuthService,
    private readonly daycareOperationsService: DaycareOperationsService,
    private readonly route: ActivatedRoute,
    private readonly router: Router
  ) {}

  ngOnInit(): void {
    const requestIdParameter: string | null = this.route.snapshot.queryParamMap.get('solicitudId');
    this.requestId = this.readRequestId(requestIdParameter);
    if (requestIdParameter !== null && this.requestId === null) {
      this.invalidRequestParameter = true;
      this.submitError = 'El identificador de solicitud no es válido.';
      return;
    }
    if (this.requestId !== null) {
      this.loadRequestDraft();
      this.loadServices();
      return;
    }
    this.restoreDraft();
    this.loadDogs(0);
    this.loadServices();
  }

  searchDogs(): void {
    this.loadDogs(0);
  }

  reloadServices(): void {
    this.loadServices();
  }

  changeDogPage(page: number): void {
    if (page >= 0 && page < this.dogTotalPages && page !== this.dogPage) {
      this.loadDogs(page);
    }
  }

  submit(): void {
    this.submitError = '';
    if (!this.isValidDate(this.date) || !this.isValidTime(this.time)
        || (this.requestId === null && (this.selectedDogId === null || this.selectedServiceId === null))
        || (this.requestId !== null && this.requestDraft?.status !== 'SOLICITADA')) {
      this.submitError = this.requestId === null
        ? 'Selecciona un perro y un servicio, e indica una fecha y una hora válidas.'
        : 'Indica una fecha y hora válidas para la cita de esta solicitud pendiente.';
      return;
    }

    if (this.requestId !== null) {
      const request: CreateGroomingAppointmentFromRequest = {
        date: this.date,
        time: this.time,
        notes: this.notes.trim() || null
      };
      this.isSubmitting = true;
      this.daycareOperationsService.createReceptionGroomingAppointmentFromRequest(
        this.requestId,
        request
      ).subscribe({
        next: (appointment) => {
          this.isSubmitting = false;
          this.clearRequestDraft();
          this.router.navigate(['/citas-peluqueria', appointment.id]);
        },
        error: (error: HttpErrorResponse) => {
          this.isSubmitting = false;
          this.handleSubmitError(error);
        }
      });
      return;
    }

    if (this.selectedDogId === null || this.selectedServiceId === null) {
      this.submitError = 'Selecciona un perro y un servicio, e indica una fecha y una hora válidas.';
      return;
    }
    const request: CreateGroomingAppointmentRequest = {
      dogId: this.selectedDogId,
      serviceId: this.selectedServiceId,
      date: this.date,
      time: this.time,
      notes: this.notes.trim() || null
    };
    this.isSubmitting = true;
    this.daycareOperationsService.createReceptionGroomingAppointment(request).subscribe({
      next: (appointment) => {
        this.isSubmitting = false;
        this.clearDraft();
        this.router.navigate(['/citas-peluqueria', appointment.id]);
      },
      error: (error: HttpErrorResponse) => {
        this.isSubmitting = false;
        this.handleSubmitError(error);
      }
    });
  }

  cancel(): void {
    if (this.requestId !== null) {
      this.clearRequestDraft();
      this.router.navigate(['/solicitudes-peluqueria', this.requestId]);
      return;
    }
    this.clearDraft();
    this.router.navigate(['/citas-peluqueria']);
  }

  openAgenda(): void {
    try {
      if (this.requestId !== null) {
        sessionStorage.setItem(this.requestDraftStorageKey(), JSON.stringify({
          date: this.date,
          time: this.time,
          notes: this.notes
        }));
        this.router.navigate(['/agenda-peluqueros'], {
          queryParams: {
            date: this.date || this.localDate(),
            time: this.time,
            durationMinutes: this.agendaDurationMinutes,
            returnTo: 'create-request',
            sourceRequestId: this.requestId
          }
        });
        return;
      }
      sessionStorage.setItem(GroomingAppointmentCreateComponent.draftStorageKey, JSON.stringify({
        selectedDogId: this.selectedDogId,
        selectedDogOption: this.dogs.find((dog) => dog.id === this.selectedDogId) || null,
        selectedServiceId: this.selectedServiceId,
        date: this.date,
        time: this.time,
        notes: this.notes,
        dogSearch: this.dogSearch
      }));
      this.router.navigate(['/agenda-peluqueros'], {
        queryParams: {
          date: this.date || this.localDate(),
          time: this.time,
          durationMinutes: this.agendaDurationMinutes,
          returnTo: 'create'
        }
      });
    } catch {
      this.submitError = 'No se pudo conservar el formulario para abrir la agenda. Inténtalo de nuevo.';
    }
  }

  logout(): void {
    this.authService.logout();
    this.router.navigate(['/login']);
  }

  private loadRequestDraft(): void {
    if (this.requestId === null) {
      return;
    }
    this.isLoadingRequest = true;
    this.daycareOperationsService.getReceptionGroomingRequest(this.requestId).subscribe({
      next: (request: GroomingRequestDetail) => {
        this.isLoadingRequest = false;
        if (request.origin !== 'B2B' || request.status !== 'SOLICITADA') {
          this.submitError = 'La solicitud ya no está pendiente o no pertenece a una guardería cliente.';
          this.requestDraft = request;
          return;
        }
        this.requestDraft = request;
        this.date = request.requestedDate;
        this.time = request.requestedTime?.slice(0, 5) || '';
        this.notes = request.notes || '';
        this.restoreRequestDraft();
      },
      error: (error: HttpErrorResponse) => {
        this.isLoadingRequest = false;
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
        this.submitError = error.status === 404
          ? 'No se encontró la solicitud indicada en tu centro.'
          : 'No se pudo cargar la solicitud. Comprueba la conexión e inténtalo de nuevo.';
      }
    });
  }

  private loadDogs(page: number): void {
    this.isLoadingDogs = true;
    this.dogsError = '';
    this.daycareOperationsService.getReceptionGroomingDogs(this.dogSearch, page, this.dogPageSize).subscribe({
      next: (result: GroomingDogOptionPage) => {
        const selectedDogStillAvailable: boolean = this.restoredDogOption !== null
          && this.restoredDogOption.id === this.selectedDogId
          && !result.items.some((dog) => dog.id === this.restoredDogOption?.id);
        this.dogs = selectedDogStillAvailable && this.restoredDogOption !== null
          ? [this.restoredDogOption, ...result.items]
          : result.items;
        this.restoredDogOption = null;
        this.dogPage = result.page;
        this.dogTotalPages = result.totalPages;
        this.isLoadingDogs = false;
      },
      error: (error: HttpErrorResponse) => {
        this.isLoadingDogs = false;
        this.handleOptionError(error, 'No se pudieron cargar los perros internos.', 'dogs');
      }
    });
  }

  private loadServices(): void {
    this.isLoadingServices = true;
    this.servicesError = '';
    this.daycareOperationsService.getReceptionGroomingServices().subscribe({
      next: (services: GroomingServiceOption[]) => {
        this.services = services;
        this.isLoadingServices = false;
      },
      error: (error: HttpErrorResponse) => {
        this.isLoadingServices = false;
        this.handleOptionError(error, 'No se pudieron cargar los servicios disponibles.', 'services');
      }
    });
  }

  private get agendaDurationMinutes(): number | null {
    if (this.requestId !== null) {
      if (this.requestDraft === null || this.requestDraft.serviceNames.length === 0) {
        return null;
      }
      let totalDuration: number = 0;
      for (const serviceName of this.requestDraft.serviceNames) {
        const service: GroomingServiceOption | undefined = this.services.find(
          (option) => option.name === serviceName
        );
        if (service === undefined || !Number.isSafeInteger(service.durationMinutes)
            || service.durationMinutes <= 0) {
          return null;
        }
        totalDuration += service.durationMinutes;
      }
      return Number.isSafeInteger(totalDuration) && totalDuration > 0 ? totalDuration : null;
    }

    const selectedService: GroomingServiceOption | undefined = this.services.find(
      (service) => service.id === this.selectedServiceId
    );
    return selectedService !== undefined && Number.isSafeInteger(selectedService.durationMinutes)
        && selectedService.durationMinutes > 0
      ? selectedService.durationMinutes
      : null;
  }

  private handleOptionError(
    error: HttpErrorResponse,
    message: string,
    target: 'dogs' | 'services'
  ): void {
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
    if (target === 'dogs') {
      this.dogsError = message;
    } else {
      this.servicesError = message;
    }
  }

  private handleSubmitError(error: HttpErrorResponse): void {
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
    if (error.status === 404) {
      this.submitError = this.requestId === null
        ? 'El perro o el servicio ya no está disponible. Actualiza las opciones e inténtalo de nuevo.'
        : 'La solicitud, el perro o uno de sus servicios ya no está disponible.';
      return;
    }
    if (error.status === 409 && this.requestId !== null) {
      this.submitError = 'La solicitud ya no está pendiente. Se volverá a consultar su estado.';
      this.loadRequestDraft();
      return;
    }
    this.submitError = error.status === 400
      ? 'Revisa los campos obligatorios y el formato de la fecha y la hora.'
      : 'No se pudo guardar la cita. El formulario conserva los datos para que puedas intentarlo de nuevo.';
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

  private isValidTime(value: string): boolean {
    return /^([01]\d|2[0-3]):[0-5]\d$/.test(value);
  }

  private restoreDraft(): void {
    try {
      const storedDraft: string | null = sessionStorage.getItem(
        GroomingAppointmentCreateComponent.draftStorageKey
      );
      if (storedDraft === null) {
        return;
      }
      this.clearDraft();
      const draft: Partial<GroomingAppointmentDraft> = JSON.parse(storedDraft) as Partial<GroomingAppointmentDraft>;
      this.selectedDogId = this.validNullableId(draft.selectedDogId);
      this.selectedServiceId = this.validNullableId(draft.selectedServiceId);
      this.date = typeof draft.date === 'string' ? draft.date : '';
      this.time = typeof draft.time === 'string' ? draft.time : '';
      this.notes = typeof draft.notes === 'string' ? draft.notes : '';
      this.dogSearch = typeof draft.dogSearch === 'string' ? draft.dogSearch : '';
      this.restoredDogOption = this.validDogOption(draft.selectedDogOption, this.selectedDogId);
    } catch {
      this.submitError = 'No se pudo restaurar el formulario anterior. Comprueba los campos antes de continuar.';
    }
  }

  private validNullableId(value: unknown): number | null {
    return typeof value === 'number' && Number.isSafeInteger(value) && value >= 0 ? value : null;
  }

  private clearDraft(): void {
    sessionStorage.removeItem(GroomingAppointmentCreateComponent.draftStorageKey);
  }

  private restoreRequestDraft(): void {
    try {
      const storedDraft: string | null = sessionStorage.getItem(this.requestDraftStorageKey());
      if (storedDraft === null) {
        return;
      }
      this.clearRequestDraft();
      const draft: Partial<GroomingRequestAppointmentDraft> =
        JSON.parse(storedDraft) as Partial<GroomingRequestAppointmentDraft>;
      if (typeof draft.date === 'string') {
        this.date = draft.date;
      }
      if (typeof draft.time === 'string') {
        this.time = draft.time;
      }
      if (typeof draft.notes === 'string') {
        this.notes = draft.notes;
      }
    } catch {
      this.submitError = 'No se pudo restaurar la fecha y hora. Comprueba los campos antes de continuar.';
    }
  }

  private requestDraftStorageKey(): string {
    return `reception-grooming-appointment-request-${this.requestId}`;
  }

  private clearRequestDraft(): void {
    sessionStorage.removeItem(this.requestDraftStorageKey());
  }

  private readRequestId(value: string | null): number | null {
    if (value === null || !/^[1-9]\d*$/.test(value)) {
      return null;
    }
    const requestId: number = Number(value);
    return Number.isSafeInteger(requestId) ? requestId : null;
  }

  private validDogOption(value: unknown, selectedDogId: number | null): GroomingDogOption | null {
    if (typeof value !== 'object' || value === null || selectedDogId === null) {
      return null;
    }
    const option = value as Partial<GroomingDogOption>;
    if (option.id !== selectedDogId || typeof option.name !== 'string'
        || (option.tutorName !== null && typeof option.tutorName !== 'string')) {
      return null;
    }
    return {
      id: option.id,
      name: option.name,
      tutorName: option.tutorName
    };
  }
}

interface GroomingAppointmentDraft {
  selectedDogId: number | null;
  selectedDogOption: GroomingDogOption | null;
  selectedServiceId: number | null;
  date: string;
  time: string;
  notes: string;
  dogSearch: string;
}

interface GroomingRequestAppointmentDraft {
  date: string;
  time: string;
  notes: string;
}
