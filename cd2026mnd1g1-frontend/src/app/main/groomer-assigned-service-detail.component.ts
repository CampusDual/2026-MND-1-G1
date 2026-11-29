import { CommonModule } from '@angular/common';
import { HttpErrorResponse } from '@angular/common/http';
import { Component, OnDestroy } from '@angular/core';
import { ActivatedRoute, Router, RouterLink } from '@angular/router';
import { Subscription } from 'rxjs';
import { AuthService } from '../core/auth.service';
import { DaycareOperationsService } from '../core/daycare-operations.service';
import {
  GroomerAssignedServiceDetail,
  GroomingAppointmentLocation
} from '../core/operational.models';

/**
 * Muestra los datos de preparación de un servicio propio confirmado.
 */
@Component({
  selector: 'app-groomer-assigned-service-detail',
  standalone: true,
  imports: [CommonModule, RouterLink],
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
