import { HttpErrorResponse } from '@angular/common/http';
import { Component, ElementRef, HostListener, OnDestroy, OnInit } from '@angular/core';
import { NavigationEnd, Router, RouterOutlet } from '@angular/router';
import { LucideChevronDown, LucideDynamicIcon, LucideLogOut } from '@lucide/angular';
import { filter, Subscription } from 'rxjs';
import { AuthService } from './core/auth.service';
import { ManagerDashboardMetrics, ManagerDashboardService } from './core/manager-dashboard.service';
import { NotificationBellComponent } from './shared/notification-bell.component';
import { DashboardCard, getDashboardCards } from './layout/dashboard.config';
import { SidebarComponent } from './layout/sidebar.component';

@Component({
  selector: 'app-root',
  imports: [LucideDynamicIcon, NotificationBellComponent, RouterOutlet, SidebarComponent],
  templateUrl: './app.component.html',
  styleUrl: './app.component.scss'
})
export class AppComponent implements OnInit, OnDestroy {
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
    return this.authService.getCurrentUser()?.username ?? '';
  }

  get userInitials(): string {
    const name: string = this.userName.trim();
    return name.slice(0, 2).toLocaleUpperCase('es-ES') || 'PC';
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

  get panelDescription(): string {
    if (this.authService.hasRole('GERENTE')) {
      return 'Supervisa la actividad y el bienestar de tu centro.';
    }
    if (this.authService.hasRole('RECEPCIONISTA') || this.authService.hasRole('ADMIN')) {
      return 'Gestiona la atención diaria y los servicios del centro.';
    }
    if (this.authService.hasRole('CUIDADOR')) {
      return 'Consulta la jornada y acompaña a cada perro.';
    }
    if (this.authService.hasRole('PELUQUERO')) {
      return 'Organiza tus citas y servicios de peluquería.';
    }
    return this.authService.getCurrentUser()?.centerType === 'CLIENTE'
      ? 'Consulta y gestiona los servicios de tu guardería.'
      : 'Encuentra la información y los servicios de tu perro.';
  }

  get greeting(): string {
    const hour: number = new Date().getHours();
    const greeting: string = hour < 12
      ? '¡Buenos días'
      : hour < 20
        ? '¡Buenas tardes'
        : '¡Buenas noches';
    return this.userName ? `${greeting}, ${this.userName}!` : `${greeting}!`;
  }

  get showNotificationBell(): boolean {
    return this.authService.hasRole('TUTOR');
  }

  get isClientDaycare(): boolean {
    return this.authService.getCurrentUser()?.centerType === 'CLIENTE';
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
        return String(this.dashboardMetrics.openIncidents);
    }
  }

  cardDetail(card: DashboardCard): string {
    if (!this.dashboardMetrics) {
      return '';
    }
    switch (card.key) {
      case 'occupancy':
        return `${this.dashboardMetrics.occupancyPercentage}% del aforo diario`;
      case 'dogs': {
        const difference: number = this.dashboardMetrics.dogsInCenter - this.dashboardMetrics.dogsYesterday;
        const comparison: string = difference === 0
          ? 'igual que ayer'
          : `${difference > 0 ? '+' : ''}${difference} vs. ayer`;
        return `${comparison} · asistieron ${this.dashboardMetrics.dogsYesterday} ayer`;
      }
      case 'grooming':
        return `${this.dashboardMetrics.pendingGroomingAppointments} pendientes`;
      case 'incidents':
        return `${this.dashboardMetrics.urgentIncidents} urgentes · datos demo`;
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
