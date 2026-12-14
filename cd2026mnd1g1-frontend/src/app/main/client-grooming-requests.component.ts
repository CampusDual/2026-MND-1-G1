import { CommonModule } from '@angular/common';
import { HttpErrorResponse } from '@angular/common/http';
import { Component, OnInit } from '@angular/core';
import { Router, RouterLink } from '@angular/router';
import { LucideCalendar, LucideCircleCheck, LucideDynamicIcon, LucideIconData, LucideScissors } from '@lucide/angular';
import { AuthService } from '../core/auth.service';
import { DaycareOperationsService } from '../core/daycare-operations.service';
import { DateFormatPipe } from '../core/date-format.pipe';
import { formatAppDate } from '../core/date-format.pipe';
import { formatSpanishShortDate } from '../core/date-format.util';
import { getSharedDogPhotoUrl } from '../core/dog-photo.util';
import { DogCardComponent } from '../shared/dog-card.component';
import { DogCardLocationIndicator, getDogCardLocationIndicator } from '../shared/dog-card-location.config';
import { ClientGroomingRequest, GroomingRequestStatus } from '../core/operational.models';
import { GroomingRequestStatusIndicator, getGroomingRequestStatusIndicator } from './grooming-request-presentation.config';

/**
 * Muestra las solicitudes de peluquería propias de una guardería cliente.
 */
@Component({
  selector: 'app-client-grooming-requests',
  standalone: true,
  imports: [CommonModule, RouterLink, LucideDynamicIcon, DogCardComponent, DateFormatPipe],
  templateUrl: './client-grooming-requests.component.html',
  styleUrl: './client-grooming-requests.component.scss'
})
export class ClientGroomingRequestsComponent implements OnInit {
  readonly calendarIcon: LucideIconData = LucideCalendar.icon;
  readonly scissorsIcon: LucideIconData = LucideScissors.icon;
  readonly appointmentCreatedIcon: LucideIconData = LucideCircleCheck.icon;
  requests: ClientGroomingRequest[] = [];
  isLoading: boolean = true;
  hasAccessError: boolean = false;
  configurationMessage: string = '';
  errorMessage: string = '';

  constructor(
    private readonly authService: AuthService,
    private readonly operationsService: DaycareOperationsService,
    private readonly router: Router
  ) {}

  ngOnInit(): void {
    this.loadRequests();
  }

  loadRequests(): void {
    this.isLoading = true;
    this.hasAccessError = false;
    this.configurationMessage = '';
    this.errorMessage = '';
    this.operationsService.getMyClientGroomingRequests().subscribe({
      next: (requests: ClientGroomingRequest[]) => {
        this.requests = requests;
        this.isLoading = false;
      },
      error: (error: HttpErrorResponse) => this.handleError(error)
    });
  }

  statusLabel(status: GroomingRequestStatus): string {
    const labels: Record<GroomingRequestStatus, string> = {
      SOLICITADA: 'Pendiente de revisión',
      CONFIRMADA: 'Aceptada',
      RECHAZADA: 'Rechazada',
      COMPLETADA: 'Completada',
      CANCELADA: 'Cancelada'
    };
    return labels[status];
  }

  statusIndicator(status: GroomingRequestStatus): GroomingRequestStatusIndicator {
    return getGroomingRequestStatusIndicator(status);
  }

  dogPhotoUrl(dogId: number): string {
    return getSharedDogPhotoUrl(dogId);
  }

  locationIndicator(location: ClientGroomingRequest['location']): DogCardLocationIndicator {
    return getDogCardLocationIndicator(location, {
      clientCenterName: this.authService.getCurrentUser()?.centerName ?? null
    });
  }

  formatDateTime(value: string): string {
    return formatAppDate(value, 'activity');
  }

  formatDate(value: string): string {
    return formatAppDate(value, 'short-current');
  }

  retry(): void {
    this.loadRequests();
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
    this.errorMessage = 'No se pudieron cargar las solicitudes. Inténtalo de nuevo.';
  }
}
