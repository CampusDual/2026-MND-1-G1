import { CommonModule } from '@angular/common';
import { HttpErrorResponse } from '@angular/common/http';
import { Component, OnDestroy, ViewChild } from '@angular/core';
import { ActivatedRoute, Router, RouterLink } from '@angular/router';
import { Subscription } from 'rxjs';
import { AuthService } from '../core/auth.service';
import { DaycareOperationsService } from '../core/daycare-operations.service';
import {
  IncidentSeverity,
  TutorIncidentNoticeDetail,
  TutorNotification
} from '../core/operational.models';
import { NotificationBellComponent } from '../shared/notification-bell.component';

/**
 * Permite consultar las novedades y los avisos de incidencia del tutor.
 */
@Component({
  selector: 'app-tutor-notifications',
  standalone: true,
  imports: [CommonModule, RouterLink, NotificationBellComponent],
  templateUrl: './tutor-notifications.component.html',
  styleUrl: './tutor-notifications.component.scss'
})
export class TutorNotificationsComponent implements OnDestroy {
  @ViewChild(NotificationBellComponent) private notificationBell?: NotificationBellComponent;

  private readonly routeSubscription: Subscription;
  private requestSubscription: Subscription = new Subscription();
  private isDetailRoute: boolean = false;
  incidentId: number | null = null;
  notifications: TutorNotification[] = [];
  incident: TutorIncidentNoticeDetail | null = null;
  loading: boolean = true;
  errorMessage: string = '';
  configurationMessage: string = '';
  notFound: boolean = false;

  constructor(
    private readonly authService: AuthService,
    private readonly operationsService: DaycareOperationsService,
    private readonly router: Router,
    route: ActivatedRoute
  ) {
    this.routeSubscription = route.paramMap.subscribe((parameters) => {
      const incidentIdParameter: string | null = parameters.get('incidentId');
      this.isDetailRoute = incidentIdParameter !== null;
      this.incidentId = this.parseIdentifier(incidentIdParameter);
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
    void this.router.navigate(['/notificaciones']);
  }

  logout(): void {
    this.authService.logout();
    void this.router.navigate(['/login']);
  }

  severityLabel(severity: IncidentSeverity): string {
    switch (severity) {
      case 'LEVE':
        return 'Leve';
      case 'MODERADA':
        return 'Moderada';
      case 'GRAVE':
        return 'Grave';
    }
  }

  private loadCurrentView(): void {
    this.requestSubscription.unsubscribe();
    this.requestSubscription = new Subscription();
    this.loading = true;
    this.errorMessage = '';
    this.configurationMessage = '';
    this.notFound = false;
    this.incident = null;
    this.notifications = [];

    if (!this.isDetailRoute) {
      this.loadNotificationList();
      return;
    }
    if (this.incidentId === null) {
      this.notFound = true;
      this.loading = false;
      return;
    }
    this.markReadAndLoadDetail(this.incidentId);
  }

  private loadNotificationList(): void {
    this.requestSubscription.add(this.operationsService.getMyNotifications().subscribe({
      next: (notifications) => {
        this.notifications = notifications;
        this.loading = false;
      },
      error: (error: HttpErrorResponse) => this.handleError(error)
    }));
  }

  private markReadAndLoadDetail(incidentId: number): void {
    this.requestSubscription.add(this.operationsService.markMyIncidentNoticeAsRead(incidentId).subscribe({
      next: () => {
        this.notificationBell?.refresh();
        this.requestSubscription.add(this.operationsService.getMyIncidentNotice(incidentId).subscribe({
          next: (incident) => {
            this.incident = incident;
            this.loading = false;
          },
          error: (error: HttpErrorResponse) => this.handleError(error)
        }));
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
      this.configurationMessage = 'La cuenta de tutor no está vinculada a una ficha. Contacta con el centro.';
      return;
    }
    this.errorMessage = 'No se pudieron cargar las notificaciones. Inténtalo de nuevo.';
  }

  private isTutorAccountNotLinked(error: HttpErrorResponse): boolean {
    const body: unknown = error.error;
    return typeof body === 'object'
      && body !== null
      && 'code' in body
      && body.code === 'TUTOR_ACCOUNT_NOT_LINKED';
  }

  private parseIdentifier(value: string | null): number | null {
    if (value === null || !/^(0|[1-9]\d*)$/.test(value)) {
      return null;
    }
    const parsed: number = Number(value);
    return Number.isSafeInteger(parsed) ? parsed : null;
  }
}
