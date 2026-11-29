import { CommonModule } from '@angular/common';
import { HttpErrorResponse } from '@angular/common/http';
import { Component, OnDestroy } from '@angular/core';
import { ActivatedRoute, Router, RouterLink } from '@angular/router';
import { Subscription } from 'rxjs';
import { AuthService } from '../core/auth.service';
import { DaycareOperationsService } from '../core/daycare-operations.service';
import { GroomerDogGroomingProfile } from '../core/operational.models';

/**
 * Muestra en modo de solo lectura los datos de pelaje y conducta autorizados.
 */
@Component({
  selector: 'app-groomer-dog-grooming-profile',
  standalone: true,
  imports: [CommonModule, RouterLink],
  templateUrl: './groomer-dog-grooming-profile.component.html',
  styleUrl: './groomer-dog-grooming-profile.component.scss'
})
export class GroomerDogGroomingProfileComponent implements OnDestroy {
  private readonly routeSubscription: Subscription;
  private requestSubscription: Subscription = new Subscription();
  serviceId: number | null = null;
  returnDate: string = '';
  profile: GroomerDogGroomingProfile | null = null;
  loading: boolean = true;
  errorMessage: string = '';
  configurationMessage: string = '';
  notFound: boolean = false;
  hasAccessError: boolean = false;

  constructor(
    private readonly authService: AuthService,
    private readonly operationsService: DaycareOperationsService,
    private readonly router: Router,
    route: ActivatedRoute
  ) {
    this.routeSubscription = route.paramMap.subscribe((parameters) => {
      this.serviceId = this.parseIdentifier(parameters.get('id'));
      this.returnDate = route.snapshot.queryParamMap.get('date') || this.localDate();
      this.loadProfile();
    });
  }

  ngOnDestroy(): void {
    this.routeSubscription.unsubscribe();
    this.requestSubscription.unsubscribe();
  }

  loadProfile(): void {
    this.requestSubscription.unsubscribe();
    this.requestSubscription = new Subscription();
    this.loading = true;
    this.errorMessage = '';
    this.configurationMessage = '';
    this.notFound = false;
    this.hasAccessError = false;
    this.profile = null;
    if (this.serviceId === null) {
      this.notFound = true;
      this.loading = false;
      return;
    }
    this.requestSubscription.add(this.operationsService
      .getMyAssignedDogGroomingProfile(this.serviceId)
      .subscribe({
        next: (profile: GroomerDogGroomingProfile) => {
          this.profile = profile;
          this.loading = false;
        },
        error: (error: HttpErrorResponse) => this.handleError(error)
      }));
  }

  returnToService(): void {
    if (this.serviceId === null) {
      void this.router.navigate(['/mis-servicios'], { queryParams: { date: this.returnDate } });
      return;
    }
    void this.router.navigate(
      ['/mis-servicios', this.serviceId],
      { queryParams: { date: this.returnDate } }
    );
  }

  hasValue(value: string | null): boolean {
    return value !== null && value.trim().length > 0;
  }

  logout(): void {
    this.authService.logout();
    void this.router.navigate(['/login']);
  }

  retry(): void {
    this.loadProfile();
  }

  private handleError(error: HttpErrorResponse): void {
    this.loading = false;
    if (error.status === 401) {
      const returnUrl: string = this.router.url;
      this.authService.logout();
      void this.router.navigate(['/login'], { queryParams: { returnUrl } });
      return;
    }
    if (error.status === 403) {
      this.hasAccessError = true;
      return;
    }
    if (error.status === 404) {
      this.notFound = true;
      return;
    }
    if (error.status === 409 && this.isGroomerConfigurationError(error)) {
      this.configurationMessage = 'Tu cuenta no está vinculada a un centro interno activo. Contacta con el centro.';
      return;
    }
    this.errorMessage = 'No se pudo cargar la ficha. Inténtalo de nuevo.';
  }

  private isGroomerConfigurationError(error: HttpErrorResponse): boolean {
    const body: unknown = error.error;
    return typeof body === 'object'
      && body !== null
      && 'code' in body
      && body.code === 'GROOMER_ACCOUNT_NOT_CONFIGURED';
  }

  private parseIdentifier(value: string | null): number | null {
    if (value === null || !/^(0|[1-9]\d*)$/.test(value)) {
      return null;
    }
    const parsed: number = Number(value);
    return Number.isSafeInteger(parsed) ? parsed : null;
  }

  private localDate(): string {
    const now: Date = new Date();
    const offset: number = now.getTimezoneOffset() * 60_000;
    return new Date(now.getTime() - offset).toISOString().slice(0, 10);
  }
}
