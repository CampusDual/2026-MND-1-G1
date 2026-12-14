import { CommonModule } from '@angular/common';
import { HttpErrorResponse } from '@angular/common/http';
import { Component, OnInit } from '@angular/core';
import { Title } from '@angular/platform-browser';
import { ActivatedRoute, Router, RouterLink } from '@angular/router';
import {
  LucideBuilding,
  LucideCircleCheck,
  LucideCircleX,
  LucideClock,
  LucideDroplets,
  LucideDynamicIcon,
  LucideIconData,
  LucidePawPrint,
  LucideScissors,
  LucideShieldCheck,
  LucideSparkles
} from '@lucide/angular';
import { AuthService } from '../core/auth.service';
import { DaycareOperationsService } from '../core/daycare-operations.service';
import { DateFormatPipe } from '../core/date-format.pipe';
import { formatAppDate } from '../core/date-format.pipe';
import { getSharedDogPhotoUrl } from '../core/dog-photo.util';
import {
  GroomingRequestDetail,
  GroomingRequestOrigin,
  GroomingRequestStatus
} from '../core/operational.models';
import { DogAvatarComponent } from '../shared/dog-avatar.component';
import { getDaycareClientOriginLabel } from '../shared/dog-card-origin.config';

type GroomingRequestAction = 'CONFIRMAR' | 'RECHAZAR';

type GroomingServiceCategory = 'bath' | 'cut' | 'hygiene' | 'treatments' | 'other';

const SERVICE_CATEGORY_BY_NAME: Readonly<Record<string, GroomingServiceCategory>> = {
  'Baño e higiene básica': 'bath',
  'Baño y secado': 'bath',
  'Baño, secado y cepillado': 'bath',
  'Baño higiénico y secado': 'bath',
  'Baño medicado (dermatológico)': 'bath',
  'Corte de pelo completo': 'cut',
  'Corte de pelo según raza': 'cut',
  'Corte de raza / Tijera completo': 'cut',
  'Corte de higiene (zona íntima, patas y cara)': 'cut',
  'Corte de uñas': 'hygiene',
  'Limpieza de oídos': 'hygiene',
  'Limpieza dental': 'hygiene',
  'Limpieza de glándulas anales': 'hygiene',
  'Hidratación de pelo y almohadillas': 'hygiene',
  'Deslanado (stripping)': 'treatments',
  'Deslanado y cuidado de manto': 'treatments',
  'Tratamiento antipulgas y garrapatas': 'treatments'
};

const SERVICE_CATEGORY_ICONS: Readonly<Record<GroomingServiceCategory, LucideIconData>> = {
  bath: LucideDroplets.icon,
  cut: LucideScissors.icon,
  hygiene: LucideSparkles.icon,
  treatments: LucideShieldCheck.icon,
  other: LucidePawPrint.icon
};

/**
 * Consulta y permite decidir una solicitud de peluquería pendiente.
 */
@Component({
  selector: 'app-reception-grooming-request-detail',
  standalone: true,
  imports: [CommonModule, LucideDynamicIcon, DogAvatarComponent, DateFormatPipe],
  templateUrl: './reception-grooming-request-detail.component.html',
  styleUrl: './reception-grooming-request-detail.component.scss'
})
export class ReceptionGroomingRequestDetailComponent implements OnInit {
  request: GroomingRequestDetail | null = null;
  isLoading: boolean = true;
  isSubmitting: boolean = false;
  hasAccessError: boolean = false;
  errorMessage: string = '';
  actionError: string = '';
  successMessage: string = '';
  pendingAction: GroomingRequestAction | null = null;
  readonly buildingIcon: LucideIconData = LucideBuilding.icon;
  readonly clockIcon: LucideIconData = LucideClock.icon;
  readonly confirmedIcon: LucideIconData = LucideCircleCheck.icon;
  readonly rejectedIcon: LucideIconData = LucideCircleX.icon;
  private requestId: number = 0;

  dogPhotoUrl(dogId: number): string {
    return getSharedDogPhotoUrl(dogId);
  }

  constructor(
    private readonly authService: AuthService,
    private readonly daycareOperationsService: DaycareOperationsService,
    private readonly route: ActivatedRoute,
    private readonly router: Router,
    private readonly title: Title
  ) {}

  ngOnInit(): void {
    this.requestId = Number(this.route.snapshot.paramMap.get('id'));
    if (!Number.isSafeInteger(this.requestId) || this.requestId < 0) {
      this.isLoading = false;
      this.errorMessage = 'No se encontró la solicitud indicada.';
      return;
    }
    this.loadRequest();
  }

  loadRequest(): void {
    this.isLoading = true;
    this.hasAccessError = false;
    this.errorMessage = '';
    this.daycareOperationsService.getReceptionGroomingRequest(this.requestId).subscribe({
      next: (request: GroomingRequestDetail) => {
        this.request = request;
        this.title.setTitle(`Solicitud · ${request.dogName}`);
        this.isLoading = false;
      },
      error: (error: HttpErrorResponse) => this.handleLoadError(error)
    });
  }

  statusLabel(status: GroomingRequestStatus): string {
    const labels: Record<GroomingRequestStatus, string> = {
      SOLICITADA: 'Pendiente',
      CONFIRMADA: 'Confirmada',
      RECHAZADA: 'Rechazada',
      COMPLETADA: 'Completada',
      CANCELADA: 'Cancelada'
    };
    return labels[status];
  }

  originLabel(origin: GroomingRequestOrigin): string {
    return origin === 'B2B' ? getDaycareClientOriginLabel() : 'Guardería interna';
  }

  daycareClientOriginLabel(): string {
    return getDaycareClientOriginLabel();
  }

  originIcon(_origin: GroomingRequestOrigin): LucideIconData {
    return this.buildingIcon;
  }

  statusIcon(status: GroomingRequestStatus): LucideIconData {
    if (status === 'SOLICITADA') {
      return this.clockIcon;
    }
    return status === 'CONFIRMADA' || status === 'COMPLETADA'
      ? this.confirmedIcon
      : this.rejectedIcon;
  }

  statusClass(status: GroomingRequestStatus): string {
    if (status === 'SOLICITADA') {
      return 'pending';
    }
    if (status === 'CONFIRMADA' || status === 'COMPLETADA') {
      return 'confirmed';
    }
    return 'rejected';
  }

  serviceCategoryIcon(serviceName: string): LucideIconData {
    const category: GroomingServiceCategory = SERVICE_CATEGORY_BY_NAME[serviceName] ?? 'other';
    return SERVICE_CATEGORY_ICONS[category];
  }

  formatDate(date: string, time: string | null): string {
    const formattedDate: string = formatAppDate(date, 'long-first');
    return time ? `${formattedDate} · ${formatAppDate(time, 'time')}` : formattedDate;
  }

  askForDecision(action: GroomingRequestAction): void {
    this.pendingAction = action;
    this.actionError = '';
    this.successMessage = '';
  }

  cancelDecision(): void {
    if (!this.isSubmitting) {
      this.pendingAction = null;
      this.actionError = '';
    }
  }

  applyDecision(): void {
    if (!this.pendingAction || !this.request || this.request.status !== 'SOLICITADA' || this.isSubmitting) {
      return;
    }
    this.isSubmitting = true;
    this.actionError = '';
    const operation = this.pendingAction === 'CONFIRMAR'
      ? this.daycareOperationsService.confirmReceptionGroomingRequest(this.requestId)
      : this.daycareOperationsService.rejectReceptionGroomingRequest(this.requestId);
    operation.subscribe({
      next: (request: GroomingRequestDetail) => {
        this.request = request;
        this.pendingAction = null;
        this.isSubmitting = false;
        this.successMessage = request.status === 'CONFIRMADA'
          ? 'La solicitud se ha confirmado.'
          : 'La solicitud se ha rechazado.';
      },
      error: (error: HttpErrorResponse) => this.handleActionError(error)
    });
  }

  startAppointmentCreation(): void {
    if (this.request === null || this.request.origin !== 'B2B' || this.request.status !== 'SOLICITADA') {
      return;
    }
    this.router.navigate(['/solicitudes-peluqueria', this.request.id, 'aceptar']);
  }

  backToList(): void {
    this.router.navigate(['/solicitudes-peluqueria']);
  }

  logout(): void {
    this.authService.logout();
    this.router.navigate(['/login']);
  }

  private handleLoadError(error: HttpErrorResponse): void {
    this.isLoading = false;
    if (error.status === 401) {
      this.redirectToLogin();
      return;
    }
    if (error.status === 403) {
      this.hasAccessError = true;
      return;
    }
    this.errorMessage = error.status === 404
      ? 'No se encontró la solicitud indicada.'
      : 'No se pudo cargar el detalle. Comprueba la conexión e inténtalo de nuevo.';
  }

  private handleActionError(error: HttpErrorResponse): void {
    this.isSubmitting = false;
    if (error.status === 401) {
      this.redirectToLogin();
      return;
    }
    if (error.status === 403) {
      this.hasAccessError = true;
      this.pendingAction = null;
      return;
    }
    this.actionError = error.status === 404
      ? 'La solicitud ya no está disponible en tu ámbito.'
      : error.status === 409
        ? 'La solicitud ya no está pendiente. Se ha actualizado su estado.'
        : 'No se pudo guardar la decisión. Inténtalo de nuevo.';
    if (error.status === 404 || error.status === 409) {
      this.pendingAction = null;
      this.loadRequest();
    }
  }

  private redirectToLogin(): void {
    const returnUrl: string = this.router.url;
    this.authService.logout();
    this.router.navigate(['/login'], { queryParams: { returnUrl } });
  }
}
