import { CommonModule } from '@angular/common';
import { HttpErrorResponse } from '@angular/common/http';
import { Component, OnDestroy, OnInit } from '@angular/core';
import { FormsModule } from '@angular/forms';
import { Router, RouterLink } from '@angular/router';
import { Subscription } from 'rxjs';
import { AuthService } from '../core/auth.service';
import { DaycareOperationsService } from '../core/daycare-operations.service';
import { TutorProfile } from '../core/operational.models';
import { NotificationBellComponent } from '../shared/notification-bell.component';

/**
 * Consulta y actualiza únicamente los datos personales editables del tutor.
 */
@Component({
  selector: 'app-tutor-profile',
  standalone: true,
  imports: [CommonModule, FormsModule, RouterLink, NotificationBellComponent],
  templateUrl: './tutor-profile.component.html',
  styleUrl: './tutor-profile.component.scss'
})
export class TutorProfileComponent implements OnInit, OnDestroy {
  private readonly subscriptions: Subscription = new Subscription();
  private etag: string | null = null;

  profile: TutorProfile | null = null;
  firstName: string = '';
  lastName: string = '';
  phone: string = '';
  loading: boolean = true;
  isSaving: boolean = false;
  errorMessage: string = '';
  configurationMessage: string = '';
  successMessage: string = '';

  constructor(
    private readonly authService: AuthService,
    private readonly operationsService: DaycareOperationsService,
    private readonly router: Router
  ) {}

  ngOnInit(): void {
    this.loadProfile();
  }

  ngOnDestroy(): void {
    this.subscriptions.unsubscribe();
  }

  loadProfile(): void {
    this.loading = true;
    this.errorMessage = '';
    this.configurationMessage = '';
    this.successMessage = '';
    this.subscriptions.add(this.operationsService.getMyProfile().subscribe({
      next: (result) => {
        this.profile = result.profile;
        this.etag = result.etag;
        this.firstName = result.profile.firstName;
        this.lastName = result.profile.lastName;
        this.phone = result.profile.phone;
        this.loading = false;
      },
      error: (error: HttpErrorResponse) => this.handleError(error)
    }));
  }

  retry(): void {
    this.loadProfile();
  }

  cancel(): void {
    if (this.profile !== null) {
      this.firstName = this.profile.firstName;
      this.lastName = this.profile.lastName;
      this.phone = this.profile.phone;
    }
    this.errorMessage = '';
    this.successMessage = '';
  }

  save(): void {
    if (this.isSaving || this.etag === null) {
      return;
    }
    const firstName: string = this.firstName.trim();
    const lastName: string = this.lastName.trim();
    const phone: string = this.phone.trim();
    if (!firstName || firstName.length > 120
        || !lastName || lastName.length > 160
        || !phone || phone.length > 30) {
      this.errorMessage = 'Revisa nombre, apellidos y teléfono. Son obligatorios y tienen límites de longitud.';
      return;
    }
    if (!window.confirm(
      `¿Confirmas actualizar tus datos?\nNombre: ${firstName}\nApellidos: ${lastName}\nTeléfono: ${phone}`
    )) {
      return;
    }

    this.isSaving = true;
    this.errorMessage = '';
    this.successMessage = '';
    this.subscriptions.add(this.operationsService.updateMyProfile({
      firstName,
      lastName,
      phone
    }, this.etag).subscribe({
      next: (result) => {
        this.profile = result.profile;
        this.etag = result.etag;
        this.firstName = result.profile.firstName;
        this.lastName = result.profile.lastName;
        this.phone = result.profile.phone;
        this.isSaving = false;
        this.successMessage = 'Tus datos personales se han actualizado.';
      },
      error: (error: HttpErrorResponse) => {
        this.isSaving = false;
        this.handleError(error);
      }
    }));
  }

  logout(): void {
    this.authService.logout();
    void this.router.navigate(['/login']);
  }

  private handleError(error: HttpErrorResponse): void {
    this.loading = false;
    this.isSaving = false;
    if (error.status === 401) {
      this.authService.logout();
      void this.router.navigate(['/login'], { queryParams: { returnUrl: this.router.url } });
      return;
    }
    if (error.status === 409) {
      this.errorMessage = typeof error.error === 'object'
        && error.error !== null
        && 'message' in error.error
        && typeof error.error.message === 'string'
          ? error.error.message
          : 'El perfil cambió desde que lo abriste. Recarga antes de guardar.';
      return;
    }
    if (error.status === 400 || error.status === 422) {
      this.errorMessage = 'Revisa los datos del formulario y vuelve a intentarlo.';
      return;
    }
    if (typeof error.error === 'object'
        && error.error !== null
        && 'code' in error.error
        && (error.error.code === 'TUTOR_ACCOUNT_NOT_LINKED'
          || error.error.code === 'TUTOR_ACCOUNT_INCONSISTENT')) {
      this.configurationMessage = 'La cuenta de tutor no tiene una vinculación válida. Contacta con el centro.';
      return;
    }
    this.errorMessage = error.status === 0
      ? 'No se puede conectar con el servicio. Inténtalo de nuevo.'
      : 'No se pudieron cargar o actualizar tus datos. Inténtalo de nuevo.';
  }
}
