import { CommonModule } from '@angular/common';
import { HttpErrorResponse } from '@angular/common/http';
import { Component, EventEmitter, Input, OnDestroy, OnInit, Output } from '@angular/core';
import { Router, RouterLink, RouterLinkActive } from '@angular/router';
import { Subscription } from 'rxjs';
import { LucideBell, LucideDynamicIcon, LucideIconData } from '@lucide/angular';
import { AuthService } from '../core/auth.service';
import { DaycareOperationsService } from '../core/daycare-operations.service';
import { NotificationAudience, NotificationRefreshService } from './notification-refresh.service';

/**
 * Muestra el contador y enlaza al listado de avisos del usuario autenticado.
 */
@Component({
  selector: 'app-notification-bell',
  standalone: true,
  imports: [CommonModule, LucideDynamicIcon, RouterLink, RouterLinkActive],
  template: `
    @if (errorMessage) {
      <button class="notification-bell error" [class.icon-only]="iconOnly" type="button" (click)="refresh()" [attr.title]="errorMessage" aria-label="Error al cargar notificaciones. Reintentar">
        <svg [lucideIcon]="icon" aria-hidden="true"></svg>
        @if (!iconOnly) {
          <span>Notificaciones</span>
        }
        <span class="notification-error" aria-hidden="true">!</span>
      </button>
    } @else {
      <a
        class="notification-bell"
        [class.icon-only]="iconOnly"
        [routerLink]="notificationsRoute"
        routerLinkActive="active"
        [routerLinkActiveOptions]="{ exact: false }"
        ariaCurrentWhenActive="page"
        [attr.aria-label]="ariaLabel"
        title="Notificaciones"
        (click)="navigationSelected.emit()">
        <svg [lucideIcon]="icon" aria-hidden="true"></svg>
        @if (!iconOnly) {
          <span>Notificaciones</span>
        }
        @if (!loading && unreadCount > 0) {
          <span class="notification-badge">{{ unreadCount }}</span>
        }
      </a>
    }
  `,
  styles: [`
    :host {
      display: block;
    }

    .notification-bell {
      position: relative;
      display: flex;
      width: 100%;
      min-height: 2.85rem;
      align-items: center;
      gap: .8rem;
      padding: .65rem .75rem;
      border: 0;
      border-radius: .65rem;
      color: #e6f0f0;
      background: transparent;
      font: inherit;
      font-size: .86rem;
      font-weight: 550;
      line-height: 1.35;
      text-align: left;
      text-decoration: none;
      cursor: pointer;
      transition: background-color 140ms ease, color 140ms ease;
    }

    .notification-bell svg {
      width: 1.15rem;
      height: 1.15rem;
      flex: none;
    }

    .notification-bell:hover,
    .notification-bell:focus-visible,
    .notification-bell.active {
      color: #fff;
      background: rgb(255 255 255 / 12%);
    }

    .notification-bell.active {
      font-weight: 750;
    }

    .notification-bell.error {
      color: #ffe4dc;
    }

    .notification-bell.icon-only {
      display: grid;
      width: 2.75rem;
      height: 2.75rem;
      min-height: 2.75rem;
      place-items: center;
      padding: 0.5rem;
      border: 1px solid #e3eceb;
      border-radius: 50%;
      color: #1e585c;
      background: #fff;
    }

    .notification-bell.icon-only:hover,
    .notification-bell.icon-only:focus-visible,
    .notification-bell.icon-only.active {
      color: #144144;
      background: #e8f1f0;
    }

    .notification-bell.icon-only svg {
      width: 1.2rem;
      height: 1.2rem;
    }

    .notification-error {
      margin-left: auto;
      font-weight: 800;
    }

    .notification-bell.icon-only .notification-error {
      position: absolute;
      top: 0.05rem;
      right: 0.1rem;
      display: grid;
      width: 1rem;
      height: 1rem;
      place-items: center;
      margin: 0;
      border-radius: 50%;
      color: #fff;
      background: #b42318;
      font-size: 0.7rem;
    }

    .notification-badge {
      margin-left: auto;
      min-width: 1.25rem;
      padding: 0.08rem 0.3rem;
      border-radius: 99px;
      background: #b42318;
      color: #fff;
      font-size: 0.7rem;
      font-weight: 700;
      line-height: 1.2;
      text-align: center;
    }

    .notification-bell.icon-only .notification-badge {
      position: absolute;
      top: -0.15rem;
      right: -0.2rem;
      min-width: 1.15rem;
      margin: 0;
      border: 2px solid #fff;
      font-size: 0.65rem;
    }
  `]
})
export class NotificationBellComponent implements OnInit, OnDestroy {
  private requestSubscription: Subscription | null = null;
  private refreshSubscription: Subscription | null = null;
  @Input() icon: LucideIconData = LucideBell.icon;
  @Input() iconOnly: boolean = false;
  @Output() navigationSelected: EventEmitter<void> = new EventEmitter<void>();
  @Input() clientDaycare: boolean = false;
  unreadCount: number = 0;
  loading: boolean = true;
  errorMessage: string = '';

  constructor(
    private readonly operationsService: DaycareOperationsService,
    private readonly authService: AuthService,
    private readonly router: Router,
    private readonly notificationRefreshService: NotificationRefreshService
  ) {}

  ngOnInit(): void {
    this.refresh();
    this.refreshSubscription = this.notificationRefreshService.refreshRequested$.subscribe((audience) => {
      const currentAudience: NotificationAudience = this.clientDaycare ? 'CLIENT_DAYCARE' : 'TUTOR';
      if (audience === currentAudience) {
        this.refresh();
      }
    });
  }

  ngOnDestroy(): void {
    this.requestSubscription?.unsubscribe();
    this.refreshSubscription?.unsubscribe();
  }

  get ariaLabel(): string {
    return this.unreadCount === 1
      ? 'Notificaciones, 1 novedad sin leer'
      : `Notificaciones, ${this.unreadCount} novedades sin leer`;
  }

  get notificationsRoute(): string {
    return this.clientDaycare ? '/guarderia-cliente/notificaciones' : '/notificaciones';
  }

  refresh(): void {
    this.requestSubscription?.unsubscribe();
    this.loading = true;
    this.errorMessage = '';
    const countRequest = this.clientDaycare
      ? this.operationsService.getClientGroomingNotificationCount()
      : this.operationsService.getMyNotificationCount();
    this.requestSubscription = countRequest.subscribe({
      next: (result) => {
        if (!Number.isSafeInteger(result.unreadCount) || result.unreadCount < 0) {
          this.errorMessage = 'El contador de novedades recibido no es válido.';
        } else {
          this.unreadCount = result.unreadCount;
        }
        this.loading = false;
      },
      error: (error: HttpErrorResponse) => {
        this.loading = false;
        if (error.status === 401) {
          this.authService.logout();
          void this.router.navigate(['/login'], { queryParams: { returnUrl: this.router.url } });
          return;
        }
        this.errorMessage = this.clientDaycare && this.isClientAccountNotConfigured(error)
          ? 'La cuenta no está vinculada a una guardería cliente activa.'
          : this.isTutorAccountNotLinked(error)
            ? 'La cuenta de tutor no está vinculada a una ficha.'
          : 'No se pudieron cargar las novedades.';
      }
    });
  }

  private isClientAccountNotConfigured(error: HttpErrorResponse): boolean {
    const body: unknown = error.error;
    return typeof body === 'object'
      && body !== null
      && 'code' in body
      && body.code === 'CLIENT_GROOMING_ACCOUNT_NOT_CONFIGURED';
  }

  private isTutorAccountNotLinked(error: HttpErrorResponse): boolean {
    const body: unknown = error.error;
    return typeof body === 'object'
      && body !== null
      && 'code' in body
      && body.code === 'TUTOR_ACCOUNT_NOT_LINKED';
  }
}
