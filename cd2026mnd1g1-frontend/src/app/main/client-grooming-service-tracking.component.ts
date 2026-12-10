import { CommonModule } from '@angular/common';
import { HttpErrorResponse } from '@angular/common/http';
import { Component, OnDestroy } from '@angular/core';
import { ActivatedRoute, Router, RouterLink } from '@angular/router';
import { LucideCalendar, LucideDynamicIcon, LucideScissors } from '@lucide/angular';
import { Subscription } from 'rxjs';
import { AuthService } from '../core/auth.service';
import { DaycareOperationsService } from '../core/daycare-operations.service';
import { formatSpanishShortDate } from '../core/date-format.util';
import { getSharedDogPhotoUrl } from '../core/dog-photo.util';
import { DogCardComponent } from '../shared/dog-card.component';
import { DogCardLocationIndicator, getDogCardLocationIndicator } from '../shared/dog-card-location.config';
import { GroomingAppointmentStatusIndicator, getGroomingAppointmentStatusIndicator } from './grooming-appointment-presentation.config';
import { ClientGroomingTrackedService, GroomingAppointmentLocation } from '../core/operational.models';

/**
 * Permite a la guardería cliente consultar sus servicios B2B confirmados y finalizados.
 */
@Component({
  selector: 'app-client-grooming-service-tracking',
  standalone: true,
  imports: [CommonModule, RouterLink, LucideDynamicIcon, DogCardComponent],
  templateUrl: './client-grooming-service-tracking.component.html',
  styleUrl: './client-grooming-service-tracking.component.scss'
})
export class ClientGroomingServiceTrackingComponent implements OnDestroy {
  readonly calendarIcon = LucideCalendar.icon;
  readonly scissorsIcon = LucideScissors.icon;
  private readonly routeSubscription: Subscription;
  private requestSubscription: Subscription = new Subscription();
  isDetailRoute: boolean = false;
  serviceId: number | null = null;
  services: ClientGroomingTrackedService[] = [];
  selectedService: ClientGroomingTrackedService | null = null;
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
      const idParameter: string | null = parameters.get('id');
      this.isDetailRoute = idParameter !== null;
      this.serviceId = this.parseIdentifier(idParameter);
      this.loadCurrentView();
    });
  }

  ngOnDestroy(): void {
    this.routeSubscription.unsubscribe();
    this.requestSubscription.unsubscribe();
  }

  get confirmedServices(): ClientGroomingTrackedService[] {
    return this.services.filter((service) => service.status === 'CONFIRMADA');
  }

  get completedServices(): ClientGroomingTrackedService[] {
    return this.services.filter((service) => service.status === 'COMPLETADA');
  }

  retry(): void {
    this.loadCurrentView();
  }

  logout(): void {
    this.authService.logout();
    void this.router.navigate(['/login']);
  }

  serviceDateTime(service: ClientGroomingTrackedService): string {
    return service.status === 'COMPLETADA' && service.completedAt !== null
      ? service.completedAt
      : service.scheduledAt;
  }

  locationLabel(location: GroomingAppointmentLocation | null): string {
    if (location === 'EN_INSTALACIONES') {
      return 'En las instalaciones';
    }
    return location === 'DESPLAZADO' ? 'A domicilio' : 'No indicada';
  }

  statusLabel(status: ClientGroomingTrackedService['status']): string {
    return status === 'CONFIRMADA' ? 'Confirmado' : 'Finalizado';
  }

  statusIndicator(status: ClientGroomingTrackedService['status']): GroomingAppointmentStatusIndicator {
    return getGroomingAppointmentStatusIndicator(status);
  }

  locationIndicator(location: GroomingAppointmentLocation | null): DogCardLocationIndicator {
    return getDogCardLocationIndicator(location, {
      clientCenterName: this.authService.getCurrentUser()?.centerName ?? null
    });
  }

  dogPhotoUrl(dogId: number): string {
    return getSharedDogPhotoUrl(dogId);
  }

  formatServiceDateTime(service: ClientGroomingTrackedService): string {
    const value: string = this.serviceDateTime(service);
    const date: string = value.slice(0, 10);
    const time: string = value.includes('T') ? value.split('T')[1].slice(0, 5) : '';
    return `${formatSpanishShortDate(date)}${time ? ` · ${time}` : ''}`;
  }

  private loadCurrentView(): void {
    this.requestSubscription.unsubscribe();
    this.requestSubscription = new Subscription();
    this.loading = true;
    this.errorMessage = '';
    this.configurationMessage = '';
    this.notFound = false;
    this.hasAccessError = false;
    this.selectedService = null;
    this.services = [];
    if (!this.isDetailRoute) {
      this.requestSubscription.add(this.operationsService.getMyClientGroomingTrackedServices().subscribe({
        next: (services) => {
          this.services = services;
          this.loading = false;
        },
        error: (error: HttpErrorResponse) => this.handleError(error)
      }));
      return;
    }
    if (this.serviceId === null) {
      this.notFound = true;
      this.loading = false;
      return;
    }
    this.requestSubscription.add(
      this.operationsService.getMyClientGroomingTrackedService(this.serviceId).subscribe({
        next: (service) => {
          this.selectedService = service;
          this.loading = false;
        },
        error: (error: HttpErrorResponse) => this.handleError(error)
      })
    );
  }

  private handleError(error: HttpErrorResponse): void {
    this.loading = false;
    if (error.status === 401) {
      this.authService.logout();
      void this.router.navigate(['/login'], { queryParams: { returnUrl: this.router.url } });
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
    if (this.isClientAccountNotConfigured(error)) {
      this.configurationMessage = 'La cuenta no está vinculada a una guardería cliente activa. Contacta con el centro.';
      return;
    }
    this.errorMessage = 'No se pudieron cargar los servicios. Inténtalo de nuevo.';
  }

  private isClientAccountNotConfigured(error: HttpErrorResponse): boolean {
    const body: unknown = error.error;
    return typeof body === 'object'
      && body !== null
      && 'code' in body
      && body.code === 'CLIENT_GROOMING_ACCOUNT_NOT_CONFIGURED';
  }

  private parseIdentifier(value: string | null): number | null {
    if (value === null || !/^[0-9]+$/.test(value)) {
      return null;
    }
    const parsed: number = Number(value);
    return Number.isSafeInteger(parsed) ? parsed : null;
  }
}
