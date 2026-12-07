import { Component, EventEmitter, HostListener, Output } from '@angular/core';
import { IsActiveMatchOptions, Router, RouterLink } from '@angular/router';
import {
  LucideDynamicIcon,
  LucideLogOut,
  LucideMenu,
  LucidePawPrint,
  LucideX
} from '@lucide/angular';
import { AuthService } from '../core/auth.service';
import { getNavigationModules, NavigationModule } from './navigation.config';
const exactMatchOptions: IsActiveMatchOptions = {
  paths: 'exact',
  queryParams: 'ignored',
  matrixParams: 'ignored',
  fragment: 'ignored'
};

const subsetMatchOptions: IsActiveMatchOptions = {
  paths: 'subset',
  queryParams: 'ignored',
  matrixParams: 'ignored',
  fragment: 'ignored'
};

/**
 * Navegación lateral compartida para las zonas autenticadas de PawCare.
 */
@Component({
  selector: 'app-sidebar',
  standalone: true,
  imports: [LucideDynamicIcon, RouterLink],
  templateUrl: './sidebar.component.html',
  styleUrl: './sidebar.component.scss'
})
export class SidebarComponent {
  readonly menuIcon = LucideMenu.icon;
  readonly closeIcon = LucideX.icon;
  readonly logoutIcon = LucideLogOut.icon;
  readonly pawIcon = LucidePawPrint.icon;
  isOpen: boolean = false;
  @Output() logoutRequested: EventEmitter<void> = new EventEmitter<void>();

  constructor(
    private readonly authService: AuthService,
    private readonly router: Router
  ) {}

  get modules(): NavigationModule[] {
    return getNavigationModules(
      (role: string) => this.authService.hasRole(role),
      this.isClientDaycare
    );
  }

  get displayName(): string {
    const user = this.authService.getCurrentUser();
    const firstName: string = user?.firstName?.trim() ?? '';
    const lastName: string = user?.lastName?.trim() ?? '';
    return firstName && lastName
      ? `${firstName} ${lastName}`
      : user?.username ?? '';
  }

  get homeRoute(): string {
    if (this.authService.hasRole('TUTOR')) {
      return this.isClientDaycare ? '/servicios-peluqueria' : '/mis-perros';
    }
    if (this.authService.hasRole('CUIDADOR')) {
      return '/mis-perros-hoy';
    }
    if (this.authService.hasRole('PELUQUERO')) {
      return '/mis-servicios';
    }
    return '/tablero-diario';
  }

  isModuleActive(module: NavigationModule): boolean {
    const isExcludedRoute: boolean = module.excludedRoutes?.some(
      (route: string) => this.router.isActive(route, subsetMatchOptions)
    ) ?? false;
    if (isExcludedRoute) {
      return false;
    }
    return this.router.isActive(
      module.route,
      module.exact ? exactMatchOptions : subsetMatchOptions
    );
  }

  get isClientDaycare(): boolean {
    return this.authService.getCurrentUser()?.centerType === 'CLIENTE';
  }

  toggleMenu(): void {
    this.isOpen = !this.isOpen;
  }

  closeMenu(): void {
    this.isOpen = false;
  }

  logout(): void {
    this.logoutRequested.emit();
  }

  @HostListener('document:keydown.escape')
  closeMenuOnEscape(): void {
    this.closeMenu();
  }
}
