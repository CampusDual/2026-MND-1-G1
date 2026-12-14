import { CommonModule } from '@angular/common';
import { HttpErrorResponse } from '@angular/common/http';
import { Component, OnDestroy, OnInit } from '@angular/core';
import { FormsModule } from '@angular/forms';
import { Router, RouterLink } from '@angular/router';
import {
  LucideCalendar,
  LucideDynamicIcon,
  LucideIconData,
  LucideScissors
} from '@lucide/angular';
import { AuthService } from '../core/auth.service';
import { DaycareOperationsService } from '../core/daycare-operations.service';
import { DateFormatPipe } from '../core/date-format.pipe';
import { formatAppDate } from '../core/date-format.pipe';
import { formatSpanishShortDate } from '../core/date-format.util';
import { getSharedDogPhotoUrl } from '../core/dog-photo.util';
import {
  GroomingRequest,
  GroomingRequestOrigin,
  GroomingRequestPage,
  GroomingRequestStatus
} from '../core/operational.models';
import { DogCardComponent } from '../shared/dog-card.component';
import {
  DogCardOriginIndicator,
  getDaycareClientOriginLabel,
  getDogCardOriginIndicator
} from '../shared/dog-card-origin.config';
import {
  GroomingRequestStatusIndicator,
  getGroomingRequestStatusIndicator
} from './grooming-request-presentation.config';

type RequestStatusTab = GroomingRequestStatus | '';

const REQUEST_STATUSES: ReadonlyArray<GroomingRequestStatus> = [
  'SOLICITADA', 'CONFIRMADA', 'RECHAZADA', 'COMPLETADA', 'CANCELADA'
];

/**
 * Lista solicitudes de peluquería recibidas por el centro de recepción.
 */
@Component({
  selector: 'app-reception-grooming-requests',
  standalone: true,
  imports: [CommonModule, FormsModule, RouterLink, LucideDynamicIcon, DogCardComponent, DateFormatPipe],
  templateUrl: './reception-grooming-requests.component.html',
  styleUrl: './reception-grooming-requests.component.scss'
})
export class ReceptionGroomingRequestsComponent implements OnInit, OnDestroy {
  private readonly pageSize: number = 25;
  private dateDebounceTimer: ReturnType<typeof setTimeout> | null = null;
  private requestSequence: number = 0;

  readonly statuses: GroomingRequestStatus[] = [...REQUEST_STATUSES];
  readonly allTabs: RequestStatusTab[] = [...REQUEST_STATUSES, ''];
  readonly calendarIcon: LucideIconData = LucideCalendar.icon;
  readonly scissorsIcon: LucideIconData = LucideScissors.icon;

  origin: GroomingRequestOrigin | '' = '';
  status: RequestStatusTab = 'SOLICITADA';
  fromDate: string = '';
  toDate: string = '';
  requests: GroomingRequest[] = [];
  currentPage: number = 0;
  totalPages: number = 0;
  totalElements: number = 0;
  isLoading: boolean = true;
  hasAccessError: boolean = false;
  errorMessage: string = '';

  constructor(
    private readonly authService: AuthService,
    private readonly daycareOperationsService: DaycareOperationsService,
    private readonly router: Router
  ) {}

  ngOnInit(): void {
    this.loadRequests();
  }

  ngOnDestroy(): void {
    this.clearDateDebounce();
  }

  loadRequests(): void {
    this.clearDateDebounce();
    const requestSequence: number = ++this.requestSequence;
    if (!this.isValidDateRange()) {
      this.isLoading = false;
      return;
    }

    this.isLoading = true;
    this.hasAccessError = false;
    this.errorMessage = '';
    this.daycareOperationsService.getReceptionGroomingRequests(
      { origin: this.origin, status: this.status, from: this.fromDate, to: this.toDate },
      this.currentPage,
      this.pageSize
    ).subscribe({
      next: (page: GroomingRequestPage) => {
        if (requestSequence !== this.requestSequence) {
          return;
        }
        this.requests = this.sortRequests(page.items);
        this.currentPage = page.page;
        this.totalPages = page.totalPages;
        this.totalElements = page.totalElements;
        this.isLoading = false;
      },
      error: (error: HttpErrorResponse) => {
        if (requestSequence === this.requestSequence) {
          this.handleError(error);
        }
      }
    });
  }

  onOriginChange(): void {
    this.currentPage = 0;
    this.loadRequests();
  }

  onDateChange(): void {
    this.clearDateDebounce();
    this.dateDebounceTimer = setTimeout(() => {
      this.dateDebounceTimer = null;
      this.currentPage = 0;
      this.loadRequests();
    }, 300);
  }

  clearFilters(): void {
    this.clearDateDebounce();
    this.origin = '';
    this.fromDate = '';
    this.toDate = '';
    this.currentPage = 0;
    this.loadRequests();
  }

  hasActiveFilters(): boolean {
    return Boolean(this.origin || this.fromDate || this.toDate);
  }

  dogPhotoUrl(dogId: number): string {
    return getSharedDogPhotoUrl(dogId);
  }

  selectStatus(status: RequestStatusTab): void {
    if (this.status === status) {
      return;
    }
    this.status = status;
    this.currentPage = 0;
    this.loadRequests();
  }

  onStatusTabKeydown(event: KeyboardEvent, status: RequestStatusTab): void {
    const currentIndex: number = this.allTabs.indexOf(status);
    let nextIndex: number = currentIndex;
    if (event.key === 'ArrowRight') {
      nextIndex = (currentIndex + 1) % this.allTabs.length;
    } else if (event.key === 'ArrowLeft') {
      nextIndex = (currentIndex - 1 + this.allTabs.length) % this.allTabs.length;
    } else if (event.key === 'Home') {
      nextIndex = 0;
    } else if (event.key === 'End') {
      nextIndex = this.allTabs.length - 1;
    } else {
      return;
    }
    event.preventDefault();
    const nextStatus: RequestStatusTab = this.allTabs[nextIndex];
    this.selectStatus(nextStatus);
    const tab: HTMLElement | null = document.querySelector(`[data-request-tab="${nextStatus || 'all'}"]`);
    tab?.focus();
  }

  changePage(page: number): void {
    if (page >= 0 && page < this.totalPages && page !== this.currentPage) {
      this.currentPage = page;
      this.loadRequests();
    }
  }

  statusLabel(status: GroomingRequestStatus): string {
    const labels: Record<GroomingRequestStatus, string> = {
      SOLICITADA: 'Pendiente',
      CONFIRMADA: 'Confirmada',
      RECHAZADA: 'Rechazada',
      COMPLETADA: 'Completada',
      CANCELADA: 'Cancelada'
    };
    return labels[status];
  }

  tabLabel(status: RequestStatusTab): string {
    if (status === '') {
      return 'Todas';
    }
    const labels: Record<GroomingRequestStatus, string> = {
      SOLICITADA: 'Pendientes',
      CONFIRMADA: 'Confirmadas',
      RECHAZADA: 'Rechazadas',
      COMPLETADA: 'Completadas',
      CANCELADA: 'Canceladas'
    };
    return labels[status];
  }

  statusIndicator(status: GroomingRequestStatus): GroomingRequestStatusIndicator {
    return getGroomingRequestStatusIndicator(status);
  }

  originIndicator(origin: GroomingRequestOrigin): DogCardOriginIndicator {
    return getDogCardOriginIndicator(origin);
  }

  daycareClientOriginLabel(): string {
    return getDaycareClientOriginLabel();
  }

  formatDate(date: string, time: string | null): string {
    return time
      ? `${formatAppDate(date, 'short-current')} · ${formatAppDate(time, 'time')}`
      : formatAppDate(date, 'short-current');
  }

  isDateExpired(request: GroomingRequest): boolean {
    return request.status === 'SOLICITADA' && request.requestedDate < this.todayDate();
  }

  logout(): void {
    this.authService.logout();
    this.router.navigate(['/login']);
  }

  private sortRequests(requests: GroomingRequest[]): GroomingRequest[] {
    const direction: number = this.status === 'SOLICITADA' ? 1 : -1;
    return [...requests].sort((first: GroomingRequest, second: GroomingRequest) => {
      const firstDate: string = `${first.requestedDate}T${first.requestedTime ?? '00:00'}`;
      const secondDate: string = `${second.requestedDate}T${second.requestedTime ?? '00:00'}`;
      return firstDate.localeCompare(secondDate) * direction;
    });
  }

  private todayDate(): string {
    const today: Date = new Date();
    const offset: number = today.getTimezoneOffset() * 60_000;
    return new Date(today.getTime() - offset).toISOString().slice(0, 10);
  }

  private clearDateDebounce(): void {
    if (this.dateDebounceTimer !== null) {
      clearTimeout(this.dateDebounceTimer);
      this.dateDebounceTimer = null;
    }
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
      return;
    }
    this.errorMessage = error.status === 400
      ? 'Los filtros indicados no tienen un formato válido.'
      : 'No se pudieron cargar las solicitudes. Comprueba la conexión e inténtalo de nuevo.';
  }

  private isValidDateRange(): boolean {
    if ((this.fromDate && !this.isValidDate(this.fromDate))
        || (this.toDate && !this.isValidDate(this.toDate))) {
      this.errorMessage = 'La fecha indicada no es válida.';
      return false;
    }
    if (this.fromDate && this.toDate && this.fromDate > this.toDate) {
      this.errorMessage = 'La fecha inicial no puede ser posterior a la fecha final.';
      return false;
    }
    return true;
  }

  private isValidDate(value: string): boolean {
    if (!/^\d{4}-\d{2}-\d{2}$/.test(value)) {
      return false;
    }
    const parsedDate: Date = new Date(`${value}T00:00:00Z`);
    return !Number.isNaN(parsedDate.getTime()) && parsedDate.toISOString().slice(0, 10) === value;
  }
}
