import { CommonModule } from '@angular/common';
import { HttpErrorResponse } from '@angular/common/http';
import { Component, OnDestroy, OnInit } from '@angular/core';
import { FormsModule } from '@angular/forms';
import { Router, RouterLink } from '@angular/router';
import { Subscription, forkJoin } from 'rxjs';
import { AuthService } from '../core/auth.service';
import { DaycareOperationsService } from '../core/daycare-operations.service';
import { DateFormatPipe } from '../core/date-format.pipe';
import { getDaycareClientOriginLabel } from '../shared/dog-card-origin.config';
import {
  ManagerDayServices,
  ManagerDaycareService,
  ManagerGroomingService,
  ManagerProfessionalAgenda,
  ManagerProfessionalOption,
  ManagerProfessionalRole
} from '../core/operational.models';

/**
 * Permite a gerencia consultar agendas y servicios diarios sin modificarlos.
 */
@Component({
  selector: 'app-manager-daily-operations',
  standalone: true,
  imports: [CommonModule, FormsModule, DateFormatPipe],
  templateUrl: './manager-daily-operations.component.html',
  styleUrls: ['./manager-daily-operations.component.scss']
})
export class ManagerDailyOperationsComponent implements OnInit, OnDestroy {
  private readonly subscriptions: Subscription = new Subscription();
  readonly weekdays: Record<number, string> = {
    1: 'Lunes',
    2: 'Martes',
    3: 'Miércoles',
    4: 'Jueves',
    5: 'Viernes',
    6: 'Sábado'
  };
  selectedDate: string = this.todayInCenterZone();
  selectedRole: ManagerProfessionalRole | '' = '';
  selectedProfessionalId: number | null = null;
  professionals: ManagerProfessionalOption[] = [];
  agenda: ManagerProfessionalAgenda | null = null;
  dayServices: ManagerDayServices | null = null;
  selectedDaycareDetail: ManagerDaycareService | null = null;
  selectedGroomingDetail: ManagerGroomingService | null = null;
  detailType: 'daycare' | 'grooming' | null = null;
  isLoading: boolean = true;
  isAgendaLoading: boolean = false;
  isDetailLoading: boolean = false;
  hasAccessError: boolean = false;
  errorMessage: string = '';

  constructor(
    private readonly authService: AuthService,
    private readonly router: Router,
    private readonly operationsService: DaycareOperationsService
  ) {}

  ngOnInit(): void {
    this.loadDashboard();
  }

  ngOnDestroy(): void {
    this.subscriptions.unsubscribe();
  }

  loadDashboard(): void {
    if (!this.isValidDate(this.selectedDate)) {
      this.errorMessage = 'La fecha indicada no es válida.';
      return;
    }
    this.isLoading = true;
    this.errorMessage = '';
    this.hasAccessError = false;
    this.subscriptions.add(forkJoin({
      professionals: this.operationsService.getManagerProfessionals(this.selectedRole),
      services: this.operationsService.getManagerDayServices(this.selectedDate)
    }).subscribe({
      next: (result): void => {
        this.professionals = result.professionals;
        this.dayServices = result.services;
        if (!this.professionals.some((professional) => professional.id === this.selectedProfessionalId)) {
          this.selectedProfessionalId = null;
          this.agenda = null;
        } else if (this.selectedProfessionalId !== null) {
          this.loadAgenda();
        }
        this.isLoading = false;
      },
      error: (error: HttpErrorResponse): void => this.handleError(error)
    }));
  }

  onDateChanged(): void {
    this.loadDashboard();
  }

  onRoleChanged(): void {
    this.selectedProfessionalId = null;
    this.agenda = null;
    this.loadDashboard();
  }

  onProfessionalChanged(id: number | null): void {
    this.selectedProfessionalId = id;
    this.agenda = null;
    if (id !== null) {
      this.loadAgenda();
    }
  }

  loadAgenda(): void {
    if (this.selectedProfessionalId === null || !this.isValidDate(this.selectedDate)) {
      return;
    }
    this.isAgendaLoading = true;
    this.errorMessage = '';
    this.subscriptions.add(this.operationsService.getManagerProfessionalAgenda(
      this.selectedProfessionalId,
      this.selectedDate
    ).subscribe({
      next: (agenda: ManagerProfessionalAgenda): void => {
        this.agenda = agenda;
        this.isAgendaLoading = false;
      },
      error: (error: HttpErrorResponse): void => {
        this.isAgendaLoading = false;
        this.handleError(error);
      }
    }));
  }

  openDaycareDetail(service: ManagerDaycareService): void {
    this.detailType = 'daycare';
    this.selectedDaycareDetail = null;
    this.selectedGroomingDetail = null;
    this.isDetailLoading = true;
    this.subscriptions.add(this.operationsService.getManagerDaycareService(service.reservationId).subscribe({
      next: (detail: ManagerDaycareService): void => {
        this.selectedDaycareDetail = detail;
        this.isDetailLoading = false;
      },
      error: (error: HttpErrorResponse): void => {
        this.isDetailLoading = false;
        this.handleError(error);
      }
    }));
  }

  openGroomingDetail(service: ManagerGroomingService): void {
    this.detailType = 'grooming';
    this.selectedDaycareDetail = null;
    this.selectedGroomingDetail = null;
    this.isDetailLoading = true;
    this.subscriptions.add(this.operationsService.getManagerGroomingService(service.appointmentId).subscribe({
      next: (detail: ManagerGroomingService): void => {
        this.selectedGroomingDetail = detail;
        this.isDetailLoading = false;
      },
      error: (error: HttpErrorResponse): void => {
        this.isDetailLoading = false;
        this.handleError(error);
      }
    }));
  }

  closeDetail(): void {
    this.detailType = null;
    this.selectedDaycareDetail = null;
    this.selectedGroomingDetail = null;
    this.isDetailLoading = false;
    this.errorMessage = '';
  }

  dayNames(days: number[]): string {
    return days.map((day) => this.weekdays[day]).filter((day) => day !== undefined).join(', ');
  }

  shiftLabel(shift: string | null): string {
    return shift === 'MANANA' ? 'Mañana' : shift === 'TARDE' ? 'Tarde' : 'Sin turno asignado';
  }

  reservationStatusLabel(status: string): string {
    const labels: Record<string, string> = {
      PENDIENTE: 'Pendiente',
      CONFIRMADA: 'Confirmada',
      EN_CURSO: 'En curso',
      COMPLETADA: 'Completada',
      CANCELADA: 'Cancelada'
    };
    return labels[status] ?? status;
  }

  appointmentStatusLabel(status: string): string {
    const labels: Record<string, string> = {
      PENDIENTE_ASIGNACION: 'Pendiente de asignación',
      SOLICITADA: 'Solicitada',
      CONFIRMADA: 'Confirmada',
      COMPLETADA: 'Completada',
      CANCELADA: 'Cancelada'
    };
    return labels[status] ?? status;
  }

  groomingOriginLabel(
    origin: ManagerGroomingService['origin'],
    internalLabel: 'Interna' | 'Guardería interna' = 'Guardería interna'
  ): string {
    return origin === 'GUARDERIA_CLIENTE_B2B' ? getDaycareClientOriginLabel() : internalLabel;
  }

  careEventLabel(type: string): string {
    const labels: Record<string, string> = {
      COMIDA: 'Comida',
      PASEO: 'Paseo',
      JUEGO: 'Juego',
      DESCANSO: 'Descanso',
      OTRO: 'Otro'
    };
    return labels[type] ?? type;
  }

  logout(): void {
    this.authService.logout();
    this.router.navigate(['/login']);
  }

  private handleError(error: HttpErrorResponse): void {
    this.isLoading = false;
    if (error.status === 401) {
      const returnUrl: string = this.router.url;
      this.authService.logout();
      this.router.navigate(['/login'], { queryParams: { returnUrl } });
      return;
    }
    if (error.status === 403) {
      this.hasAccessError = true;
      this.errorMessage = 'Tu cuenta no tiene permiso para consultar la operación del centro.';
      return;
    }
    this.errorMessage = error.status === 400 || error.status === 422
      ? 'La fecha o los filtros indicados no son válidos.'
      : error.status === 404
        ? 'El profesional o el servicio ya no está disponible en este centro.'
        : 'No se pudieron cargar los datos. Comprueba la conexión e inténtalo de nuevo.';
  }

  private isValidDate(value: string): boolean {
    if (!/^\d{4}-\d{2}-\d{2}$/.test(value)) {
      return false;
    }
    const parsedDate: Date = new Date(`${value}T00:00:00Z`);
    return !Number.isNaN(parsedDate.getTime()) && parsedDate.toISOString().slice(0, 10) === value;
  }

  private todayInCenterZone(): string {
    return new Intl.DateTimeFormat('en-CA', { timeZone: 'Europe/Madrid' }).format(new Date());
  }
}
