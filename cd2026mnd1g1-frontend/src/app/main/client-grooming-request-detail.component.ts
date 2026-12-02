import { CommonModule } from '@angular/common';
import { HttpErrorResponse } from '@angular/common/http';
import { Component, OnInit } from '@angular/core';
import { ActivatedRoute, Router, RouterLink } from '@angular/router';
import { AuthService } from '../core/auth.service';
import { DaycareOperationsService } from '../core/daycare-operations.service';
import { NotificationBellComponent } from '../shared/notification-bell.component';
import {
  ClientGroomingRequestDetail,
  GroomingAppointmentStatus,
  GroomingRequestStatus
} from '../core/operational.models';

/**
 * Muestra los datos permitidos de una solicitud propia y sus citas enlazadas.
 */
@Component({
  selector: 'app-client-grooming-request-detail',
  standalone: true,
  imports: [CommonModule, RouterLink, NotificationBellComponent],
  templateUrl: './client-grooming-request-detail.component.html',
  styleUrl: './client-grooming-request-detail.component.scss'
})
export class ClientGroomingRequestDetailComponent implements OnInit {
  request: ClientGroomingRequestDetail | null = null;
  isLoading: boolean = true;
  hasAccessError: boolean = false;
  configurationMessage: string = '';
  errorMessage: string = '';
  private requestId: number = 0;

  constructor(
    private readonly authService: AuthService,
    private readonly operationsService: DaycareOperationsService,
    private readonly route: ActivatedRoute,
    private readonly router: Router
  ) {}

  ngOnInit(): void {
    this.requestId = Number(this.route.snapshot.paramMap.get('id'));
    if (!Number.isSafeInteger(this.requestId) || this.requestId < 1) {
      this.isLoading = false;
      this.errorMessage = 'La solicitud no existe o no está accesible.';
      return;
    }
    this.loadRequest();
  }

  loadRequest(): void {
    this.isLoading = true;
    this.hasAccessError = false;
    this.configurationMessage = '';
    this.errorMessage = '';
    this.operationsService.getMyClientGroomingRequest(this.requestId).subscribe({
      next: (request: ClientGroomingRequestDetail) => {
        this.request = request;
        this.isLoading = false;
      },
      error: (error: HttpErrorResponse) => this.handleError(error)
    });
  }

  requestStatusLabel(status: GroomingRequestStatus): string {
    const labels: Record<GroomingRequestStatus, string> = {
      SOLICITADA: 'Pendiente de revisión',
      CONFIRMADA: 'Aceptada',
      RECHAZADA: 'Rechazada',
      COMPLETADA: 'Completada',
      CANCELADA: 'Cancelada'
    };
    return labels[status];
  }

  appointmentStatusLabel(status: GroomingAppointmentStatus): string {
    const labels: Record<GroomingAppointmentStatus, string> = {
      PENDIENTE_ASIGNACION: 'Pendiente de asignación',
      SOLICITADA: 'Solicitada',
      CONFIRMADA: 'Confirmada',
      COMPLETADA: 'Completada',
      CANCELADA: 'Cancelada'
    };
    return labels[status];
  }

  formatDate(value: string): string {
    return new Intl.DateTimeFormat('es-ES', {
      weekday: 'long',
      day: 'numeric',
      month: 'long',
      year: 'numeric',
      timeZone: 'UTC'
    }).format(new Date(`${value}T12:00:00Z`));
  }

  retry(): void {
    this.loadRequest();
  }

  logout(): void {
    this.authService.logout();
    void this.router.navigate(['/login']);
  }

  private handleError(error: HttpErrorResponse): void {
    this.isLoading = false;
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
    if (error.status === 409) {
      this.configurationMessage = 'Tu cuenta no está vinculada a una guardería cliente activa.';
      return;
    }
    this.errorMessage = error.status === 404
      ? 'La solicitud no existe o no está accesible.'
      : 'No se pudo cargar el detalle. Inténtalo de nuevo.';
  }
}
