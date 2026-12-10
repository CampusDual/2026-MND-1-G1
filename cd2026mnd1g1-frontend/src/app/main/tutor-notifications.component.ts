import { CommonModule } from '@angular/common';
import { HttpErrorResponse } from '@angular/common/http';
import { Component, OnDestroy } from '@angular/core';
import { ActivatedRoute, Router, RouterLink } from '@angular/router';
import { Subscription } from 'rxjs';
import {
  LucideIconData
} from '@lucide/angular';
import { AuthService } from '../core/auth.service';
import { DaycareOperationsService } from '../core/daycare-operations.service';
import {
  getNotificationSeverityStyle,
  getNotificationTypeStyle,
  NotificationVisualStyle
} from '../core/notification-style.config';
import { NotificationRefreshService } from '../shared/notification-refresh.service';
import {
  ActivityFilterGroupComponent,
  ActivityFilterOption
} from '../shared/activity-filter-group.component';
import { ActivityItemComponent } from '../shared/activity-item.component';
import {
  IncidentSeverity,
  TutorNotificationType,
  TutorIncidentNoticeDetail,
  TutorNotification
} from '../core/operational.models';

type NotificationFilter = 'ALL' | 'INCIDENTS' | 'SUMMARIES';

interface NotificationDayGroup {
  key: string;
  label: string;
  notifications: TutorNotification[];
}

/**
 * Permite consultar las novedades y los avisos de incidencia del tutor.
 */
@Component({
  selector: 'app-tutor-notifications',
  standalone: true,
  imports: [CommonModule, RouterLink, ActivityFilterGroupComponent, ActivityItemComponent],
  templateUrl: './tutor-notifications.component.html',
  styleUrl: './tutor-notifications.component.scss'
})
export class TutorNotificationsComponent implements OnDestroy {
  private readonly routeSubscription: Subscription;
  private requestSubscription: Subscription = new Subscription();
  private isDetailRoute: boolean = false;
  incidentId: number | null = null;
  notifications: TutorNotification[] = [];
  activeFilter: NotificationFilter = 'ALL';
  incident: TutorIncidentNoticeDetail | null = null;
  loading: boolean = true;
  errorMessage: string = '';
  configurationMessage: string = '';
  notFound: boolean = false;
  readonly summaryIcon: LucideIconData = getNotificationTypeStyle('RESUMEN_DIARIO').icon;
  readonly incidentIcon: LucideIconData = getNotificationTypeStyle('AVISO_INCIDENCIA').icon;
  get filterOptions(): ActivityFilterOption[] {
    return [
      { id: 'ALL', label: 'Todas', count: this.notifications.length },
      { id: 'INCIDENTS', label: 'Incidencias', count: this.incidentCount, icon: this.incidentIcon },
      { id: 'SUMMARIES', label: 'Resúmenes', count: this.summaryCount, icon: this.summaryIcon }
    ];
  }

  get filteredNotifications(): TutorNotification[] {
    if (this.activeFilter === 'INCIDENTS') {
      return this.notifications.filter((item) => item.type === 'AVISO_INCIDENCIA');
    }
    if (this.activeFilter === 'SUMMARIES') {
      return this.notifications.filter((item) => item.type === 'RESUMEN_DIARIO');
    }
    return this.notifications;
  }

  get notificationGroups(): NotificationDayGroup[] {
    const sortedNotifications: TutorNotification[] = [...this.filteredNotifications]
      .sort((first, second) =>
        new Date(second.occurredAt).getTime() - new Date(first.occurredAt).getTime());
    const groupedNotifications: Map<string, TutorNotification[]> = new Map();

    for (const notification of sortedNotifications) {
      const key: string = this.dateKey(new Date(notification.occurredAt));
      const group: TutorNotification[] = groupedNotifications.get(key) ?? [];
      group.push(notification);
      groupedNotifications.set(key, group);
    }

    return Array.from(groupedNotifications, ([key, notifications]) => ({
      key,
      label: this.dayGroupLabel(new Date(notifications[0].occurredAt)),
      notifications
    }));
  }

  get incidentCount(): number {
    return this.notifications.filter((item) => item.type === 'AVISO_INCIDENCIA').length;
  }

  get summaryCount(): number {
    return this.notifications.filter((item) => item.type === 'RESUMEN_DIARIO').length;
  }

  get filterEmptyMessage(): string {
    return this.activeFilter === 'INCIDENTS' ? 'No tienes incidencias' : 'No tienes resúmenes';
  }

  constructor(
    private readonly authService: AuthService,
    private readonly operationsService: DaycareOperationsService,
    private readonly notificationRefreshService: NotificationRefreshService,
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
    return getNotificationSeverityStyle(severity).label;
  }

  notificationStyle(type: TutorNotificationType): NotificationVisualStyle {
    return getNotificationTypeStyle(type);
  }

  notificationAppearance(notification: TutorNotification): NotificationVisualStyle {
    return notification.type === 'RESUMEN_DIARIO'
      ? getNotificationTypeStyle(notification.type)
      : getNotificationSeverityStyle(notification.severity);
  }

  severityStyle(severity: IncidentSeverity | null): NotificationVisualStyle {
    return getNotificationSeverityStyle(severity);
  }

  setFilter(filter: string): void {
    if (filter === 'ALL' || filter === 'INCIDENTS' || filter === 'SUMMARIES') {
      this.activeFilter = filter;
    }
  }

  formatTime(value: string): string {
    return new Intl.DateTimeFormat('es-ES', {
      hour: '2-digit',
      minute: '2-digit'
    }).format(new Date(value));
  }

  private dayGroupLabel(date: Date): string {
    const today: Date = new Date();
    const todayStart: Date = new Date(today.getFullYear(), today.getMonth(), today.getDate());
    const dateStart: Date = new Date(date.getFullYear(), date.getMonth(), date.getDate());
    const yesterdayStart: Date = new Date(todayStart);
    yesterdayStart.setDate(yesterdayStart.getDate() - 1);
    const isCurrentYear: boolean = date.getFullYear() === today.getFullYear();
    const dateLabel: string = new Intl.DateTimeFormat('es-ES', {
      weekday: 'long',
      day: 'numeric',
      month: 'long',
      ...(!isCurrentYear ? { year: 'numeric' as const } : {})
    }).format(date);
    const capitalizedDateLabel: string = dateLabel.charAt(0).toLocaleUpperCase('es-ES')
      + dateLabel.slice(1);

    if (dateStart.getTime() === todayStart.getTime()) {
      return `Hoy · ${capitalizedDateLabel}`;
    }
    if (dateStart.getTime() === yesterdayStart.getTime()) {
      return `Ayer · ${capitalizedDateLabel}`;
    }
    return capitalizedDateLabel;
  }

  private dateKey(date: Date): string {
    const year: number = date.getFullYear();
    const month: string = String(date.getMonth() + 1).padStart(2, '0');
    const day: string = String(date.getDate()).padStart(2, '0');
    return `${year}-${month}-${day}`;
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
        this.notificationRefreshService.requestRefresh('TUTOR');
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
