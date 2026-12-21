import { CommonModule } from '@angular/common';
import { HttpErrorResponse } from '@angular/common/http';
import { Component, OnDestroy, OnInit } from '@angular/core';
import { FormsModule } from '@angular/forms';
import { Router, RouterLink } from '@angular/router';
import {
  LucideCalendarPlus,
  LucideDynamicIcon,
  LucideRefreshCw,
  LucideLayoutGrid,
  LucideSearch,
  LucideHouse,
  LucideUserRound,
  LucideX,
} from '@lucide/angular';
import {
  Observable,
  Subject,
  Subscription,
  catchError,
  debounceTime,
  distinctUntilChanged,
  map,
  of,
  switchMap,
  tap
} from 'rxjs';
import { AuthService } from '../core/auth.service';
import { DaycareOperationsService } from '../core/daycare-operations.service';
import { DateFormatPipe } from '../core/date-format.pipe';
import { formatAppDate } from '../core/date-format.pipe';
import { formatSpanishLongDate } from '../core/date-format.util';
import { getSharedDogPhotoUrl } from '../core/dog-photo.util';
import { ReceptionNavigationStateService } from '../core/reception-navigation-state.service';
import { DogCardComponent } from '../shared/dog-card.component';
import {
  ReceptionPresenceStatus,
  ReservationModality,
  ReceptionReservation,
  ReceptionReservationPage
} from '../core/operational.models';
import {
  getModalityIndicator,
  getPresenceIndicator,
  getPresenceIndicatorForReservation,
  getReservationStatusLabel,
  ModalityIndicator,
  PresenceIndicator
} from './reservation-presentation.config';

type ReservationLoadResult =
  | { kind: 'success'; page: ReceptionReservationPage }
  | { kind: 'error'; error: HttpErrorResponse };

/**
 * Consulta de solo lectura de reservas para recepción.
 */
@Component({
  selector: 'app-it-works',
  standalone: true,
  imports: [CommonModule, FormsModule, LucideDynamicIcon, RouterLink, DogCardComponent, DateFormatPipe],
  templateUrl: './it-works.component.html',
  styleUrls: ['./it-works.component.scss']
})
export class ItWorksComponent implements OnInit, OnDestroy {
  private readonly pageSize: number = 50;
  private readonly loadRequests: Subject<{ date: string; page: number }> = new Subject();
  private readonly searchRequests: Subject<string> = new Subject();
  private readonly subscriptions: Subscription = new Subscription();

  readonly refreshIcon = LucideRefreshCw.icon;
  readonly newReservationIcon = LucideCalendarPlus.icon;
  readonly groupIcon = LucideLayoutGrid.icon;
  readonly caregiverIcon = LucideUserRound.icon;
  readonly tutorIcon = LucideHouse.icon;
  readonly searchIcon = LucideSearch.icon;
  readonly clearSearchIcon = LucideX.icon;

  selectedDate: string = '';
  searchTerm: string = '';
  appliedSearchTerm: string = '';
  reservations: ReceptionReservation[] = [];
  currentPage: number = 0;
  totalPages: number = 0;
  totalElements: number = 0;
  isLoading: boolean = true;
  hasAccessError: boolean = false;
  errorMessage: string = '';

  constructor(
    private readonly authService: AuthService,
    private readonly router: Router,
    private readonly daycareOperationsService: DaycareOperationsService,
    private readonly navigationState: ReceptionNavigationStateService
  ) {}

  ngOnInit(): void {
    this.searchTerm = this.navigationState.getReservationSearchTerm();
    this.appliedSearchTerm = this.normalizeSearchTerm(this.searchTerm);
    this.subscriptions.add(this.searchRequests.pipe(
      debounceTime(200),
      distinctUntilChanged()
    ).subscribe((searchTerm: string) => {
      this.appliedSearchTerm = this.normalizeSearchTerm(searchTerm);
    }));

    this.subscriptions.add(this.loadRequests.pipe(
      tap(() => {
        this.isLoading = true;
        this.hasAccessError = false;
        this.errorMessage = '';
        this.reservations = [];
        this.totalElements = 0;
        this.totalPages = 0;
      }),
      switchMap(({ date, page }): Observable<ReservationLoadResult> =>
        this.daycareOperationsService.getReceptionReservations(date, page, this.pageSize).pipe(
          map((result: ReceptionReservationPage): ReservationLoadResult => ({ kind: 'success', page: result })),
          catchError((error: HttpErrorResponse) =>
            of<ReservationLoadResult>({ kind: 'error', error })
          )
        )
      )
    ).subscribe((result: ReservationLoadResult) => this.handleLoadResult(result)));

    this.selectedDate = this.navigationState.getSelectedDate() ?? this.getTodayDateInCenterZone();
    this.navigationState.setSelectedDate(this.selectedDate);
    this.requestReservations(0);
  }

  canCreateGroomingAppointment(): boolean {
    return this.authService.hasRole('RECEPCIONISTA');
  }

  canManageCapacity(): boolean {
    return this.authService.hasRole('GERENTE');
  }

  canManageGroups(): boolean {
    return this.authService.hasRole('GERENTE');
  }

  ngOnDestroy(): void {
    this.subscriptions.unsubscribe();
  }

  onDateChanged(): void {
    if (!this.isValidDate(this.selectedDate)) {
      this.reservations = [];
      this.errorMessage = 'La fecha indicada no es válida.';
      this.isLoading = false;
      return;
    }

    this.navigationState.setSelectedDate(this.selectedDate);
    this.requestReservations(0);
  }

  loadReservations(): void {
    this.requestReservations(this.currentPage);
  }

  changePage(page: number): void {
    if (page >= 0 && page < this.totalPages && page !== this.currentPage) {
      this.requestReservations(page);
    }
  }

  get filteredReservations(): ReceptionReservation[] {
    if (!this.appliedSearchTerm) {
      return this.reservations;
    }
    return this.reservations.filter((reservation: ReceptionReservation) =>
      [
        reservation.dogName,
        reservation.tutorName,
        reservation.groupName,
        reservation.caregiverName
      ].some((value: string | null) =>
        value !== null && this.normalizeSearchTerm(value).includes(this.appliedSearchTerm)
      )
    );
  }

  get hasActiveSearch(): boolean {
    return this.appliedSearchTerm.length > 0;
  }

  onSearchChanged(searchTerm: string): void {
    this.searchTerm = searchTerm;
    this.navigationState.setReservationSearchTerm(searchTerm);
    this.searchRequests.next(searchTerm);
  }

  clearSearch(): void {
    this.onSearchChanged('');
  }

  onSearchEscape(event: Event): void {
    event.preventDefault();
    this.clearSearch();
  }

  missingAssignmentClass(reservation: ReceptionReservation): string {
    return reservation.presenceStatus === 'EN_EL_CENTRO' ? 'missing-in-center' : 'missing-muted';
  }

  statusLabel(status: ReceptionReservation['status']): string {
    return getReservationStatusLabel(status);
  }

  modalityLabel(modality: ReceptionReservation['modality']): string {
    return this.modalityIndicator(modality).label;
  }

  modalityIndicator(modality: ReservationModality): ModalityIndicator {
    return getModalityIndicator(modality);
  }

  presenceLabel(status: ReceptionPresenceStatus): string {
    return getPresenceIndicator(status).label;
  }

  presenceIndicator(reservation: ReceptionReservation): PresenceIndicator | null {
    return getPresenceIndicatorForReservation(reservation.status, reservation.presenceStatus);
  }

  dogPhotoUrl(dogId: number): string {
    return getSharedDogPhotoUrl(dogId);
  }

  canRegisterArrival(reservation: ReceptionReservation): boolean {
    return reservation.date === this.getTodayDateInCenterZone()
      && reservation.status === 'CONFIRMADA'
      && reservation.presenceStatus === 'SIN_ENTRADA_REGISTRADA';
  }

  canRegisterDeparture(reservation: ReceptionReservation): boolean {
    return reservation.status === 'EN_CURSO' && reservation.presenceStatus === 'EN_EL_CENTRO';
  }

  displayDate(date: string): string {
    return formatAppDate(date, 'long-first');
  }

  logout(): void {
    this.authService.logout();
    this.router.navigate(['/login']);
  }

  private requestReservations(page: number): void {
    this.currentPage = page;
    this.loadRequests.next({ date: this.selectedDate, page });
  }

  private handleLoadResult(result: ReservationLoadResult): void {
    this.isLoading = false;
    if (result.kind === 'success') {
      this.reservations = this.sortReservations(result.page.items);
      this.currentPage = result.page.page;
      this.totalPages = result.page.totalPages;
      this.totalElements = result.page.totalElements;
      return;
    }

    if (result.error.status === 401) {
      this.requireLogin();
      return;
    }
    if (result.error.status === 403) {
      this.hasAccessError = true;
      return;
    }
    this.errorMessage = result.error.status === 400
      ? 'La fecha o la página solicitada no tienen un formato válido.'
      : 'No se pudieron cargar las reservas. Comprueba la conexión e inténtalo de nuevo.';
  }

  private requireLogin(): void {
    const returnUrl: string = this.router.url;
    this.authService.logout();
    this.router.navigate(['/login'], { queryParams: { returnUrl } });
  }

  private sortReservations(reservations: ReceptionReservation[]): ReceptionReservation[] {
    return reservations
      .map((reservation: ReceptionReservation, index: number) => ({ reservation, index }))
      .sort((left, right) => {
        const leftPriority: number = getPresenceIndicatorForReservation(
          left.reservation.status,
          left.reservation.presenceStatus
        )?.priority ?? 4;
        const rightPriority: number = getPresenceIndicatorForReservation(
          right.reservation.status,
          right.reservation.presenceStatus
        )?.priority ?? 4;
        return leftPriority - rightPriority || left.index - right.index;
      })
      .map(({ reservation }) => reservation);
  }

  private normalizeSearchTerm(value: string): string {
    return value.normalize('NFD')
      .replace(/[\u0300-\u036f]/g, '')
      .toLocaleLowerCase('es-ES')
      .trim();
  }

  private isValidDate(value: string): boolean {
    if (!/^\d{4}-\d{2}-\d{2}$/.test(value)) {
      return false;
    }
    const parsedDate: Date = new Date(`${value}T00:00:00Z`);
    return !Number.isNaN(parsedDate.getTime()) && parsedDate.toISOString().slice(0, 10) === value;
  }

  private getTodayDateInCenterZone(): string {
    const parts: Intl.DateTimeFormatPart[] = new Intl.DateTimeFormat('en-CA', {
      timeZone: 'Europe/Madrid',
      year: 'numeric',
      month: '2-digit',
      day: '2-digit'
    }).formatToParts(new Date());
    const values: Map<string, string> = new Map(parts.map((part) => [part.type, part.value]));
    return `${values.get('year')}-${values.get('month')}-${values.get('day')}`;
  }
}
