import { CommonModule } from '@angular/common';
import { HttpErrorResponse } from '@angular/common/http';
import { Component, OnDestroy } from '@angular/core';
import { ActivatedRoute, Router, RouterLink } from '@angular/router';
import { Subscription } from 'rxjs';
import { AuthService } from '../core/auth.service';
import { DaycareOperationsService } from '../core/daycare-operations.service';
import { ReservationStatus, TutorReservation } from '../core/operational.models';
import { NotificationBellComponent } from '../shared/notification-bell.component';

/**
 * Consulta las reservas propias del tutor sin ofrecer acciones de escritura.
 */
@Component({
  selector: 'app-tutor-reservations',
  standalone: true,
  imports: [CommonModule, RouterLink, NotificationBellComponent],
  templateUrl: './tutor-reservations.component.html',
  styleUrl: './tutor-reservations.component.scss'
})
export class TutorReservationsComponent implements OnDestroy {
  private readonly routeSubscription: Subscription;
  private requestSubscription: Subscription = new Subscription();
  private isDetailRoute: boolean = false;
  reservationId: number | null = null;
  reservations: TutorReservation[] = [];
  reservation: TutorReservation | null = null;
  loading: boolean = true;
  errorMessage: string = '';
  configurationMessage: string = '';
  notFound: boolean = false;
  readonly today: string = this.getCenterDate();

  constructor(
    private readonly authService: AuthService,
    private readonly operationsService: DaycareOperationsService,
    private readonly router: Router,
    route: ActivatedRoute
  ) {
    this.routeSubscription = route.paramMap.subscribe((parameters) => {
      const idParameter: string | null = parameters.get('id');
      this.isDetailRoute = idParameter !== null;
      this.reservationId = this.parseIdentifier(idParameter);
      this.loadCurrentView();
    });
  }

  ngOnDestroy(): void {
    this.routeSubscription.unsubscribe();
    this.requestSubscription.unsubscribe();
  }

  get upcomingReservations(): TutorReservation[] {
    return this.reservations
      .filter((reservation) => reservation.date >= this.today)
      .sort((left, right) => left.date.localeCompare(right.date) || left.id - right.id);
  }

  get historicalReservations(): TutorReservation[] {
    return this.reservations
      .filter((reservation) => reservation.date < this.today)
      .sort((left, right) => right.date.localeCompare(left.date) || right.id - left.id);
  }

  retry(): void {
    this.loadCurrentView();
  }

  returnToReservations(): void {
    void this.router.navigate(['/mis-reservas']);
  }

  logout(): void {
    this.authService.logout();
    void this.router.navigate(['/login']);
  }

  statusLabel(status: ReservationStatus): string {
    const labels: Record<ReservationStatus, string> = {
      PENDIENTE: 'Pendiente',
      CONFIRMADA: 'Confirmada',
      EN_CURSO: 'En curso',
      COMPLETADA: 'Completada',
      CANCELADA: 'Cancelada'
    };
    return labels[status];
  }

  private loadCurrentView(): void {
    this.requestSubscription.unsubscribe();
    this.requestSubscription = new Subscription();
    const reservationId: number | null = this.reservationId;
    this.loading = true;
    this.errorMessage = '';
    this.configurationMessage = '';
    this.notFound = false;
    this.reservation = null;
    this.reservations = [];
    if (this.isDetailRoute) {
      if (reservationId === null) {
        this.notFound = true;
        this.loading = false;
        return;
      }
      this.loadReservationDetail(reservationId);
      return;
    }
    this.requestSubscription.add(this.operationsService.getMyReservations().subscribe({
      next: (reservations) => {
        this.reservations = reservations;
        this.loading = false;
      },
      error: (error: HttpErrorResponse) => this.handleError(error)
    }));
  }

  private loadReservationDetail(reservationId: number): void {
    this.requestSubscription.add(this.operationsService.getMyReservation(reservationId).subscribe({
      next: (reservation) => {
        this.reservation = reservation;
        this.loading = false;
      },
      error: (error: HttpErrorResponse) => this.handleError(error)
    }));
  }

  private handleError(error: HttpErrorResponse): void {
    this.loading = false;
    if (error.status === 401) {
      this.authService.logout();
      void this.router.navigate(['/login'], { queryParams: { returnUrl: this.router.url } });
      return;
    }
    if (error.status === 404) {
      this.notFound = true;
      return;
    }
    if (this.isTutorAccountNotLinked(error)) {
      this.configurationMessage = 'La cuenta de tutor no tiene una vinculación válida. Contacta con el centro.';
      return;
    }
    this.errorMessage = 'No se pudieron cargar las reservas. Inténtalo de nuevo.';
  }

  private isTutorAccountNotLinked(error: HttpErrorResponse): boolean {
    const body: unknown = error.error;
    return typeof body === 'object'
      && body !== null
      && 'code' in body
      && (body.code === 'TUTOR_ACCOUNT_NOT_LINKED' || body.code === 'TUTOR_ACCOUNT_INCONSISTENT');
  }

  private parseIdentifier(value: string | null): number | null {
    if (value === null || !/^(0|[1-9]\d*)$/.test(value)) {
      return null;
    }
    const parsed: number = Number(value);
    return Number.isSafeInteger(parsed) ? parsed : null;
  }

  private getCenterDate(): string {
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
