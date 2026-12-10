import { CommonModule } from '@angular/common';
import { HttpErrorResponse } from '@angular/common/http';
import { Component, OnDestroy } from '@angular/core';
import { ActivatedRoute, Router, RouterLink } from '@angular/router';
import { LucideBell, LucideCalendar, LucideDynamicIcon, LucideIconData, LucideScissors } from '@lucide/angular';
import { Subscription } from 'rxjs';
import { AuthService } from '../core/auth.service';
import { DaycareOperationsService } from '../core/daycare-operations.service';
import { formatSpanishShortDate } from '../core/date-format.util';
import { getSharedDogPhotoUrl } from '../core/dog-photo.util';
import { DogCardComponent } from '../shared/dog-card.component';
import { DogCardLocationIndicator, getDogCardLocationIndicator } from '../shared/dog-card-location.config';
import { NotificationRefreshService } from '../shared/notification-refresh.service';
import {
  ClientGroomingNotification,
  ClientGroomingNotificationDetail,
  ClientGroomingNotificationType,
  GroomingAppointmentStatus
} from '../core/operational.models';
import { GroomingRequestStatusIndicator, getGroomingRequestStatusIndicator } from './grooming-request-presentation.config';

/**
 * Permite consultar avisos B2B y abrir el detalle de la solicitud relacionada.
 */
@Component({
  selector: 'app-client-grooming-notifications',
  standalone: true,
  imports: [CommonModule, RouterLink, LucideDynamicIcon, DogCardComponent],
  templateUrl: './client-grooming-notifications.component.html',
  styleUrl: './client-grooming-notifications.component.scss'
})
export class ClientGroomingNotificationsComponent implements OnDestroy {
  readonly calendarIcon: LucideIconData = LucideCalendar.icon;
  readonly scissorsIcon: LucideIconData = LucideScissors.icon;
  readonly notificationIcon: LucideIconData = LucideBell.icon;
  private readonly routeSubscription: Subscription;
  private requestSubscription: Subscription = new Subscription();
  isDetailRoute: boolean = false;
  notificationId: number | null = null;
  notifications: ClientGroomingNotification[] = [];
  notification: ClientGroomingNotificationDetail | null = null;
  loading: boolean = true;
  errorMessage: string = '';
  configurationMessage: string = '';
  notFound: boolean = false;

  constructor(
    private readonly authService: AuthService,
    private readonly operationsService: DaycareOperationsService,
    private readonly notificationRefreshService: NotificationRefreshService,
    private readonly router: Router,
    route: ActivatedRoute
  ) {
    this.routeSubscription = route.paramMap.subscribe((parameters) => {
      const notificationIdParameter: string | null = parameters.get('id');
      this.isDetailRoute = notificationIdParameter !== null;
      this.notificationId = this.parseIdentifier(notificationIdParameter);
      this.loadCurrentView();
    });
  }

  ngOnDestroy(): void {
    this.routeSubscription.unsubscribe();
    this.requestSubscription.unsubscribe();
  }

  retry(): void {
    this.loadCurrentView();
  }

  returnToNotifications(): void {
    void this.router.navigate(['/guarderia-cliente/notificaciones']);
  }

  logout(): void {
    this.authService.logout();
    void this.router.navigate(['/login']);
  }

  notificationTypeLabel(type: ClientGroomingNotificationType): string {
    return type === 'CONFIRMACION' ? 'Confirmación' : 'Rechazo';
  }

  statusIndicator(type: ClientGroomingNotificationType): GroomingRequestStatusIndicator {
    return getGroomingRequestStatusIndicator(type === 'CONFIRMACION' ? 'CONFIRMADA' : 'RECHAZADA');
  }

  occurredAtLabel(value: string): string {
    const date: string = value.slice(0, 10);
    const time: string = value.includes('T') ? value.split('T')[1].slice(0, 5) : '';
    return `${formatSpanishShortDate(date)}${time ? ` · ${time}` : ''}`;
  }

  appointmentStatusLabel(status: GroomingAppointmentStatus): string {
    switch (status) {
      case 'PENDIENTE_ASIGNACION':
        return 'Pendiente de asignación';
      case 'SOLICITADA':
        return 'Solicitada';
      case 'CONFIRMADA':
        return 'Confirmada';
      case 'COMPLETADA':
        return 'Completada';
      case 'CANCELADA':
        return 'Cancelada';
    }
  }

  dogPhotoUrl(dogId: number): string {
    return getSharedDogPhotoUrl(dogId);
  }

  locationIndicator(location: ClientGroomingNotification['location']): DogCardLocationIndicator {
    return getDogCardLocationIndicator(location, {
      clientCenterName: this.authService.getCurrentUser()?.centerName ?? null
    });
  }

  private loadCurrentView(): void {
    this.requestSubscription.unsubscribe();
    this.requestSubscription = new Subscription();
    this.loading = true;
    this.errorMessage = '';
    this.configurationMessage = '';
    this.notFound = false;
    this.notification = null;
    this.notifications = [];
    if (!this.isDetailRoute) {
      this.loadNotificationList();
      return;
    }
    if (this.notificationId === null) {
      this.notFound = true;
      this.loading = false;
      return;
    }
    this.markReadAndLoadDetail(this.notificationId);
  }

  private loadNotificationList(): void {
    this.requestSubscription.add(this.operationsService.getMyClientGroomingNotifications().subscribe({
      next: (notifications) => {
        this.notifications = notifications;
        this.loading = false;
      },
      error: (error: HttpErrorResponse) => this.handleError(error)
    }));
  }

  private markReadAndLoadDetail(notificationId: number): void {
    this.requestSubscription.add(
      this.operationsService.markMyClientGroomingNotificationAsRead(notificationId).subscribe({
        next: () => {
          this.notificationRefreshService.requestRefresh('CLIENT_DAYCARE');
          this.requestSubscription.add(
            this.operationsService.getMyClientGroomingNotification(notificationId).subscribe({
              next: (notification) => {
                this.notification = notification;
                this.loading = false;
              },
              error: (error: HttpErrorResponse) => this.handleError(error)
            })
          );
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
    if (error.status === 404) {
      this.notFound = true;
      return;
    }
    if (this.isClientAccountNotConfigured(error)) {
      this.configurationMessage = 'La cuenta no está vinculada a una guardería cliente activa. Contacta con el centro.';
      return;
    }
    this.errorMessage = 'No se pudieron cargar los avisos. Inténtalo de nuevo.';
  }

  private isClientAccountNotConfigured(error: HttpErrorResponse): boolean {
    const body: unknown = error.error;
    return typeof body === 'object'
      && body !== null
      && 'code' in body
      && body.code === 'CLIENT_GROOMING_ACCOUNT_NOT_CONFIGURED';
  }

  private parseIdentifier(value: string | null): number | null {
    if (value === null || !/^[1-9]\d*$/.test(value)) {
      return null;
    }
    const parsed: number = Number(value);
    return Number.isSafeInteger(parsed) ? parsed : null;
  }
}
