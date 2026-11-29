import { CommonModule } from '@angular/common';
import { HttpErrorResponse } from '@angular/common/http';
import { Component, OnDestroy } from '@angular/core';
import { FormsModule } from '@angular/forms';
import { ActivatedRoute, Router, RouterLink } from '@angular/router';
import { Subscription } from 'rxjs';
import { AuthService } from '../core/auth.service';
import { DaycareOperationsService } from '../core/daycare-operations.service';
import {
  GroomerAssignedServiceDetail,
  GroomingAppointmentLocation,
  GroomingAppointmentStatus,
  GroomingServiceCompletion
} from '../core/operational.models';

/**
 * Muestra el detalle y permite registrar la finalización de un servicio propio.
 */
@Component({
  selector: 'app-groomer-assigned-service-detail',
  standalone: true,
  imports: [CommonModule, FormsModule, RouterLink],
  templateUrl: './groomer-assigned-service-detail.component.html',
  styleUrl: './groomer-assigned-service-detail.component.scss'
})
export class GroomerAssignedServiceDetailComponent implements OnDestroy {
  private readonly routeSubscription: Subscription;
  private requestSubscription: Subscription = new Subscription();
  serviceId: number | null = null;
  returnDate: string = '';
  service: GroomerAssignedServiceDetail | null = null;
  loading: boolean = true;
  errorMessage: string = '';
  configurationMessage: string = '';
  notFound: boolean = false;
  hasAccessError: boolean = false;
  observations: string = '';
  isReviewingCompletion: boolean = false;
  completionInProgress: boolean = false;
  completionErrorMessage: string = '';
  completionSuccessMessage: string = '';

  constructor(
    private readonly authService: AuthService,
    private readonly operationsService: DaycareOperationsService,
    private readonly router: Router,
    route: ActivatedRoute
  ) {
    this.routeSubscription = route.paramMap.subscribe((parameters) => {
      this.serviceId = this.parseIdentifier(parameters.get('id'));
      this.returnDate = route.snapshot.queryParamMap.get('date') || this.localDate();
      this.loadService();
    });
  }

  ngOnDestroy(): void {
    this.routeSubscription.unsubscribe();
    this.requestSubscription.unsubscribe();
  }

  loadService(): void {
    this.requestSubscription.unsubscribe();
    this.requestSubscription = new Subscription();
    this.loading = true;
    this.errorMessage = '';
    this.configurationMessage = '';
    this.notFound = false;
    this.hasAccessError = false;
    this.isReviewingCompletion = false;
    this.completionInProgress = false;
    this.completionErrorMessage = '';
    this.completionSuccessMessage = '';
    this.observations = '';
    this.service = null;
    if (this.serviceId === null) {
      this.notFound = true;
      this.loading = false;
      return;
    }
    this.requestSubscription.add(this.operationsService
      .getMyAssignedGroomingService(this.serviceId)
      .subscribe({
        next: (service: GroomerAssignedServiceDetail) => {
          this.service = service;
          this.loading = false;
        },
        error: (error: HttpErrorResponse) => this.handleError(error)
      }));
  }

  returnToServices(): void {
    void this.router.navigate(['/mis-servicios'], { queryParams: { date: this.returnDate } });
  }

  openGroomingProfile(): void {
    if (this.serviceId === null) {
      return;
    }
    void this.router.navigate(
      ['/mis-servicios', this.serviceId, 'ficha'],
      { queryParams: { date: this.returnDate } }
    );
  }

  beginCompletion(): void {
    if (this.service?.status !== 'CONFIRMADA') {
      return;
    }
    this.completionErrorMessage = '';
    this.isReviewingCompletion = true;
  }

  cancelCompletionReview(): void {
    this.isReviewingCompletion = false;
    this.completionErrorMessage = '';
  }

  confirmCompletion(): void {
    if (this.serviceId === null || this.service?.status !== 'CONFIRMADA' || this.completionInProgress) {
      return;
    }
    this.completionInProgress = true;
    this.completionErrorMessage = '';
    this.requestSubscription.add(this.operationsService
      .completeMyAssignedGroomingService(this.serviceId, {
        observations: this.observations.trim() || null
      })
      .subscribe({
        next: (completion: GroomingServiceCompletion) => {
          if (this.service === null) {
            this.completionInProgress = false;
            return;
          }
          this.service = {
            ...this.service,
            status: completion.status,
            completionObservations: completion.observations,
            completedAt: completion.completedAt
          };
          this.completionInProgress = false;
          this.isReviewingCompletion = false;
          this.completionSuccessMessage = 'El servicio se ha registrado y finalizado correctamente.';
        },
        error: (error: HttpErrorResponse) => this.handleCompletionError(error)
      }));
  }

  statusLabel(status: GroomingAppointmentStatus): string {
    const labels: Record<GroomingAppointmentStatus, string> = {
      PENDIENTE_ASIGNACION: 'Pendiente de asignación',
      SOLICITADA: 'Solicitada',
      CONFIRMADA: 'Confirmada · asignada',
      COMPLETADA: 'Finalizada',
      CANCELADA: 'Cancelada'
    };
    return labels[status];
  }

  stateMessage(status: GroomingAppointmentStatus): string {
    if (status === 'COMPLETADA') {
      return 'Este servicio ya está finalizado y se conserva en tu histórico.';
    }
    if (status === 'CANCELADA') {
      return 'Este servicio está cancelado y no se puede registrar ni finalizar.';
    }
    return 'Este servicio no está en un estado que permita finalizarlo.';
  }

  formatCompletionDate(value: string): string {
    return new Intl.DateTimeFormat('es-ES', {
      dateStyle: 'medium',
      timeStyle: 'short'
    }).format(new Date(value));
  }

  originLabel(origin: GroomerAssignedServiceDetail['origin']): string {
    return origin === 'B2B' ? 'B2B · Guardería cliente' : 'Guardería interna';
  }

  locationLabel(location: GroomingAppointmentLocation | null): string {
    if (location === null) {
      return 'Sin indicar';
    }
    return location === 'DESPLAZADO' ? 'Desplazado' : 'En las instalaciones';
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

  logout(): void {
    this.authService.logout();
    void this.router.navigate(['/login']);
  }

  retry(): void {
    this.loadService();
  }

  private handleError(error: HttpErrorResponse): void {
    this.loading = false;
    if (error.status === 401) {
      const returnUrl: string = this.router.url;
      this.authService.logout();
      void this.router.navigate(['/login'], { queryParams: { returnUrl } });
      return;
    }
    if (error.status === 403) {
      this.hasAccessError = true;
      return;
    }
    if (error.status === 404) {
      this.notFound = true;
      return;
    }
    if (error.status === 409 && this.isGroomerConfigurationError(error)) {
      this.configurationMessage = 'Tu cuenta no está vinculada a un centro interno activo. Contacta con el centro.';
      return;
    }
    this.errorMessage = 'No se pudo cargar el detalle del servicio. Inténtalo de nuevo.';
  }

  private handleCompletionError(error: HttpErrorResponse): void {
    this.completionInProgress = false;
    if (error.status === 401) {
      const returnUrl: string = this.router.url;
      this.authService.logout();
      void this.router.navigate(['/login'], { queryParams: { returnUrl } });
      return;
    }
    if (error.status === 403) {
      this.hasAccessError = true;
      return;
    }
    if (error.status === 404) {
      this.notFound = true;
      return;
    }
    if (error.status === 409) {
      const currentStatus: GroomingAppointmentStatus | null = this.currentStatusFromError(error);
      if (currentStatus !== null && this.service !== null) {
        this.service = { ...this.service, status: currentStatus };
        this.isReviewingCompletion = false;
        this.completionErrorMessage = this.stateMessage(currentStatus);
        return;
      }
    }
    this.completionErrorMessage = 'No se pudo finalizar el servicio. Revisa el estado e inténtalo de nuevo.';
  }

  private currentStatusFromError(error: HttpErrorResponse): GroomingAppointmentStatus | null {
    const body: unknown = error.error;
    if (typeof body !== 'object' || body === null || !('currentStatus' in body)) {
      return null;
    }
    const status: unknown = body.currentStatus;
    if (status === 'PENDIENTE_ASIGNACION'
        || status === 'SOLICITADA'
        || status === 'CONFIRMADA'
        || status === 'COMPLETADA'
        || status === 'CANCELADA') {
      return status;
    }
    return null;
  }

  private isGroomerConfigurationError(error: HttpErrorResponse): boolean {
    const body: unknown = error.error;
    return typeof body === 'object'
      && body !== null
      && 'code' in body
      && body.code === 'GROOMER_ACCOUNT_NOT_CONFIGURED';
  }

  private parseIdentifier(value: string | null): number | null {
    if (value === null || !/^(0|[1-9]\d*)$/.test(value)) {
      return null;
    }
    const parsed: number = Number(value);
    return Number.isSafeInteger(parsed) ? parsed : null;
  }

  private localDate(): string {
    const now: Date = new Date();
    const offset: number = now.getTimezoneOffset() * 60_000;
    return new Date(now.getTime() - offset).toISOString().slice(0, 10);
  }
}
