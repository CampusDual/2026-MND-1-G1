import { CommonModule } from '@angular/common';
import { HttpErrorResponse } from '@angular/common/http';
import { Component, OnInit } from '@angular/core';
import { FormsModule } from '@angular/forms';
import { ActivatedRoute, Router, RouterLink } from '@angular/router';
import { LucideBuilding2, LucideClock, LucideDynamicIcon, LucideIconData, LucideUserRound } from '@lucide/angular';
import { AuthService } from '../core/auth.service';
import { DaycareOperationsService } from '../core/daycare-operations.service';
import { DateFormatPipe } from '../core/date-format.pipe';
import { formatAppDate } from '../core/date-format.pipe';
import { formatSpanishLongDate } from '../core/date-format.util';
import { getSharedDogPhotoUrl } from '../core/dog-photo.util';
import { GroomerAssignedService, GroomingAppointmentLocation } from '../core/operational.models';
import { DogCardComponent } from '../shared/dog-card.component';
import { DogCardLocationIndicator, getDogCardLocationIndicator } from '../shared/dog-card-location.config';
import { DogCardOriginIndicator, getDogCardOriginIndicator } from '../shared/dog-card-origin.config';
import {
  GroomingAppointmentStatusIndicator,
  getGroomingAppointmentStatusIndicator
} from './grooming-appointment-presentation.config';

/**
 * Lista los servicios confirmados del peluquero autenticado.
 */
@Component({
  selector: 'app-groomer-assigned-services',
  standalone: true,
  imports: [CommonModule, FormsModule, RouterLink, LucideDynamicIcon, DogCardComponent, DateFormatPipe],
  templateUrl: './groomer-assigned-services.component.html',
  styleUrl: './groomer-assigned-services.component.scss'
})
export class GroomerAssignedServicesComponent implements OnInit {
  readonly clockIcon: LucideIconData = LucideClock.icon;
  readonly caregiverIcon: LucideIconData = LucideUserRound.icon;
  readonly daycareIcon: LucideIconData = LucideBuilding2.icon;
  date: string = '';
  services: GroomerAssignedService[] = [];
  loading: boolean = true;
  errorMessage: string = '';
  configurationMessage: string = '';
  hasAccessError: boolean = false;

  constructor(
    private readonly authService: AuthService,
    private readonly operationsService: DaycareOperationsService,
    private readonly router: Router,
    private readonly route: ActivatedRoute
  ) {}

  ngOnInit(): void {
    this.date = this.route.snapshot.queryParamMap.get('date') || this.localDate();
    this.loadServices();
  }

  loadServices(): void {
    this.errorMessage = '';
    this.configurationMessage = '';
    this.hasAccessError = false;
    if (!this.isValidDate(this.date)) {
      this.errorMessage = 'Selecciona una fecha válida.';
      return;
    }
    this.loading = true;
    this.operationsService.getMyAssignedGroomingServices(this.date).subscribe({
      next: (services: GroomerAssignedService[]) => {
        this.services = services;
        this.loading = false;
      },
      error: (error: HttpErrorResponse) => this.handleError(error)
    });
  }

  get timelineServices(): GroomerAssignedService[] {
    return [...this.services].sort((first, second) =>
      first.time.localeCompare(second.time) || first.id - second.id
    );
  }

  dogPhotoUrl(dogId: number): string {
    return getSharedDogPhotoUrl(dogId);
  }

  endTime(service: GroomerAssignedService): string {
    const timeParts: RegExpMatchArray | null =
      /^([01]\d|2[0-3]):([0-5]\d)(?::[0-5]\d(?:\.\d+)?)?$/.exec(service.time);
    if (timeParts === null || !Number.isSafeInteger(service.durationMinutes)
        || service.durationMinutes <= 0) {
      return formatAppDate(service.time, 'time');
    }
    const endMinutes: number = Number(timeParts[1]) * 60
      + Number(timeParts[2])
      + service.durationMinutes;
    return formatAppDate(endMinutes % 1440, 'time');
  }

  originIndicator(origin: GroomerAssignedService['origin']): DogCardOriginIndicator {
    return getDogCardOriginIndicator(origin);
  }

  locationIndicator(location: GroomingAppointmentLocation | null): DogCardLocationIndicator {
    return getDogCardLocationIndicator(location);
  }

  statusLabel(status: GroomerAssignedService['status']): string {
    return status === 'COMPLETADA' ? 'Finalizada' : 'Confirmada · asignada';
  }

  statusIndicator(status: GroomerAssignedService['status']): GroomingAppointmentStatusIndicator {
    return getGroomingAppointmentStatusIndicator(status);
  }

  customerIcon(origin: GroomerAssignedService['origin']): LucideIconData {
    return origin === 'B2B' ? this.daycareIcon : this.caregiverIcon;
  }

  formatDate(date: string): string {
    return formatAppDate(date, 'long-first');
  }

  logout(): void {
    this.authService.logout();
    void this.router.navigate(['/login']);
  }

  retry(): void {
    this.loadServices();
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
    if (error.status === 409 && this.isGroomerConfigurationError(error)) {
      this.configurationMessage = 'Tu cuenta no está vinculada a un centro interno activo. Contacta con el centro.';
      return;
    }
    this.errorMessage = 'No se pudieron cargar los servicios asignados. Inténtalo de nuevo.';
  }

  private isGroomerConfigurationError(error: HttpErrorResponse): boolean {
    const body: unknown = error.error;
    return typeof body === 'object'
      && body !== null
      && 'code' in body
      && body.code === 'GROOMER_ACCOUNT_NOT_CONFIGURED';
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
}
