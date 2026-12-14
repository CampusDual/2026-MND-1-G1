import { NgTemplateOutlet } from '@angular/common';
import { HttpErrorResponse } from '@angular/common/http';
import { Component, ElementRef, HostListener, OnDestroy, OnInit } from '@angular/core';
import { NavigationEnd, Router, RouterLink, RouterOutlet } from '@angular/router';
import { LucideChevronDown, LucideDynamicIcon, LucideLogOut } from '@lucide/angular';
import { filter, Subscription } from 'rxjs';
import { AuthService } from './core/auth.service';
import { ManagerDashboardMetrics, ManagerDashboardService } from './core/manager-dashboard.service';
import { NotificationBellComponent } from './shared/notification-bell.component';
import { DashboardCard, getDashboardCards } from './layout/dashboard.config';
import { SidebarComponent } from './layout/sidebar.component';

@Component({
  selector: 'app-root',
  imports: [LucideDynamicIcon, NgTemplateOutlet, NotificationBellComponent, RouterLink, RouterOutlet, SidebarComponent],
  templateUrl: './app.component.html',
  styleUrl: './app.component.scss'
})
export class AppComponent implements OnInit, OnDestroy {
  readonly occupancyHelpText: string =
    'Cada reserva de día completo ocupa una plaza por la mañana y otra por la tarde. '
    + 'Consulta el detalle por grupo en Ocupación y aforo.';
  private readonly occupancyPercentageFormatter: Intl.NumberFormat = new Intl.NumberFormat('es-ES', {
    minimumFractionDigits: 1,
    maximumFractionDigits: 1
  });

  private navigationSubscription: Subscription | null = null;
  private dashboardSubscription: Subscription | null = null;
  private managerDashboardRequested: boolean = false;
  dashboardMetrics: ManagerDashboardMetrics | null = null;
  dashboardError: string = '';
  dashboardLoading: boolean = false;
  userMenuOpen: boolean = false;
  readonly chevronDownIcon = LucideChevronDown.icon;
  readonly logoutIcon = LucideLogOut.icon;

  constructor(
    private readonly authService: AuthService,
    private readonly router: Router,
    private readonly managerDashboardService: ManagerDashboardService,
    private readonly elementRef: ElementRef<HTMLElement>
  ) {}

  ngOnInit(): void {
    this.loadManagerDashboard();
    this.navigationSubscription = this.router.events
      .pipe(filter((event): event is NavigationEnd => event instanceof NavigationEnd))
      .subscribe(() => this.loadManagerDashboard());
  }

  ngOnDestroy(): void {
    this.navigationSubscription?.unsubscribe();
    this.dashboardSubscription?.unsubscribe();
  }

  shouldShowSidebar(): boolean {
    const currentPath: string = this.router.url.split(/[?#]/, 1)[0];
    return this.authService.isAuthenticated()
      && currentPath !== '/'
      && currentPath !== '/login';
  }

  get dashboardCards(): DashboardCard[] {
    return getDashboardCards((role: string) => this.authService.hasRole(role));
  }

  get userName(): string {
    const user = this.authService.getCurrentUser();
    const firstName: string = user?.firstName?.trim() ?? '';
    const lastName: string = user?.lastName?.trim() ?? '';
    return firstName && lastName
      ? `${firstName} ${lastName}`
      : user?.username ?? '';
  }

  get userInitials(): string {
    const user = this.authService.getCurrentUser();
    const firstName: string = user?.firstName?.trim() ?? '';
    const lastName: string = user?.lastName?.trim() ?? '';
    const initials: string = firstName && lastName
      ? `${firstName.charAt(0)}${lastName.charAt(0)}`
      : (user?.username ?? '').trim().slice(0, 2);
    return initials.toLocaleUpperCase('es-ES') || 'PC';
  }

  get userRole(): string {
    if (this.authService.hasRole('GERENTE')) {
      return 'Gerente';
    }
    if (this.authService.hasRole('RECEPCIONISTA')) {
      return 'Recepción';
    }
    if (this.authService.hasRole('ADMIN')) {
      return 'Administrador';
    }
    if (this.authService.hasRole('CUIDADOR')) {
      return 'Cuidador';
    }
    if (this.authService.hasRole('PELUQUERO')) {
      return 'Peluquería';
    }
    if (this.authService.hasRole('TUTOR')) {
      return this.authService.getCurrentUser()?.centerType === 'CLIENTE'
        ? 'Guardería cliente'
        : 'Tutor';
    }
    return 'Usuario';
  }

  get greeting(): string {
    const hour: number = new Date().getHours();
    const greeting: string = hour < 12
      ? '¡Buenos días'
      : hour < 20
        ? '¡Buenas tardes'
        : '¡Buenas noches';
    const firstName: string = this.authService.getCurrentUser()?.firstName?.trim() ?? '';
    const greetingName: string = firstName || this.authService.getCurrentUser()?.username || '';
    return greetingName ? `${greeting}, ${greetingName}!` : `${greeting}!`;
  }

  get showNotificationBell(): boolean {
    return this.authService.hasRole('TUTOR');
  }

  get isClientDaycare(): boolean {
    return this.authService.getCurrentUser()?.centerType === 'CLIENTE';
  }

  get todayDate(): string {
    const parts: Intl.DateTimeFormatPart[] = new Intl.DateTimeFormat('en-CA', {
      timeZone: 'Europe/Madrid',
      year: 'numeric',
      month: '2-digit',
      day: '2-digit'
    }).formatToParts(new Date());
    const values: Map<string, string> = new Map(parts.map((part) => [part.type, part.value]));
    return `${values.get('year') ?? ''}-${values.get('month') ?? ''}-${values.get('day') ?? ''}`;
  }

  get graveCountLabel(): string {
    const count: number = this.dashboardMetrics?.incidentsToday.graves ?? 0;
    return `${count} ${count === 1 ? 'grave' : 'graves'}`;
  }

  cardValue(card: DashboardCard): string {
    if (!this.dashboardMetrics) {
      return '—';
    }
    switch (card.key) {
      case 'occupancy':
        return `${this.dashboardMetrics.occupiedPlaces}/${this.dashboardMetrics.totalPlaces}`;
      case 'dogs':
        return String(this.dashboardMetrics.dogsInCenter);
      case 'grooming':
        return String(this.dashboardMetrics.groomingAppointments);
      case 'incidents':
        return String(this.dashboardMetrics.incidentsToday.total);
    }
  }

  cardDetail(card: DashboardCard): string {
    if (!this.dashboardMetrics) {
      return '';
    }
    switch (card.key) {
      case 'occupancy':
        return `${this.occupancyPercentageFormatter.format(this.dashboardMetrics.occupancyPercentage)} % del aforo diario (mañana + tarde)`;
      case 'dogs': {
        const difference: number = this.dashboardMetrics.dogsInCenter - this.dashboardMetrics.dogsYesterday;
        const comparison: string = difference === 0
          ? 'igual que ayer'
          : `${difference > 0 ? '+' : ''}${difference} vs. ayer`;
        return `${comparison} · asistieron ${this.dashboardMetrics.dogsYesterday} ayer`;
      }
      case 'grooming':
        return `${this.dashboardMetrics.pendingGroomingAppointments} pendientes`;
      case 'incidents': {
        const breakdown: string[] = [
          this.incidentSeverityLabel(this.dashboardMetrics.incidentsToday.leves, 'leve', 'leves'),
          this.incidentSeverityLabel(this.dashboardMetrics.incidentsToday.moderadas, 'moderada', 'moderadas'),
          this.incidentSeverityLabel(this.dashboardMetrics.incidentsToday.graves, 'grave', 'graves')
        ].filter((label: string) => label.length > 0);
        return breakdown.length === 0 ? 'Sin incidencias hoy' : breakdown.join(' · ');
      }
    }
  }

  cardProgress(card: DashboardCard): number {
    const percentage: number = this.dashboardMetrics?.occupancyPercentage ?? 0;
    return card.key === 'occupancy' ? Math.min(100, Math.max(0, percentage)) : 0;
  }

  retryDashboard(): void {
    this.managerDashboardRequested = false;
    this.loadManagerDashboard();
  }

  toggleUserMenu(): void {
    this.userMenuOpen = !this.userMenuOpen;
  }

  closeUserMenu(): void {
    this.userMenuOpen = false;
  }

  logout(): void {
    this.closeUserMenu();
    this.authService.logout();
    void this.router.navigate(['/login']);
  }

  @HostListener('document:click', ['$event'])
  closeUserMenuOnOutsideClick(event: MouseEvent): void {
    const target: EventTarget | null = event.target;
    const menuWrapper: Element | null = this.elementRef.nativeElement.querySelector('.user-menu-wrapper');
    if (!(target instanceof Node) || !menuWrapper?.contains(target)) {
      this.closeUserMenu();
    }
  }

  @HostListener('document:keydown.escape')
  closeUserMenuOnEscape(): void {
    this.closeUserMenu();
  }

  private incidentSeverityLabel(count: number, singular: string, plural: string): string {
    return count === 0 ? '' : `${count} ${count === 1 ? singular : plural}`;
  }

  private loadManagerDashboard(): void {
    if (!this.shouldShowSidebar() || !this.authService.hasRole('GERENTE')) {
      this.dashboardSubscription?.unsubscribe();
      this.dashboardSubscription = null;
      this.managerDashboardRequested = false;
      this.dashboardMetrics = null;
      this.dashboardError = '';
      this.dashboardLoading = false;
      return;
    }
    if (this.managerDashboardRequested) {
      return;
    }

    this.managerDashboardRequested = true;
    this.dashboardLoading = true;
    this.dashboardError = '';
    this.dashboardSubscription = this.managerDashboardService.getMetrics().subscribe({
      next: (metrics: ManagerDashboardMetrics): void => {
        this.dashboardMetrics = metrics;
        this.dashboardLoading = false;
      },
      error: (error: HttpErrorResponse): void => {
        this.dashboardLoading = false;
        if (error.status === 401) {
          this.authService.logout();
          void this.router.navigate(['/login'], { queryParams: { returnUrl: this.router.url } });
          return;
        }
        this.dashboardError = 'No se pudieron cargar los indicadores del centro.';
      }
    });
  }
}
