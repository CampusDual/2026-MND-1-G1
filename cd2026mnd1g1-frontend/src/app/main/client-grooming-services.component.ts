import { CommonModule } from '@angular/common';
import { HttpErrorResponse } from '@angular/common/http';
import { Component, OnInit } from '@angular/core';
import { FormsModule } from '@angular/forms';
import { Title } from '@angular/platform-browser';
import { Router, RouterLink } from '@angular/router';
import {
  LucideClock,
  LucideDynamicIcon,
  LucideIconData,
  LucideInfo,
  LucideListChecks,
  LucideSearch,
} from '@lucide/angular';
import { AuthService } from '../core/auth.service';
import { DaycareOperationsService } from '../core/daycare-operations.service';
import { getSharedDogPhotoUrl } from '../core/dog-photo.util';
import { GROOMING_HOURS } from '../core/grooming-config';
import {
  GROOMING_SERVICE_CATEGORIES,
  GroomingServiceCategoryId,
  getGroomingServiceCategoryIcon,
  getGroomingServiceCategoryId
} from '../core/grooming-service-category.config';
import { DogAvatarComponent } from '../shared/dog-avatar.component';
import {
  ClientGroomingDog,
  ClientGroomingService,
  GroomingRequestDetail
} from '../core/operational.models';

interface ClientServiceCategory {
  id: GroomingServiceCategoryId;
  title: string;
  icon: LucideIconData;
  services: ClientGroomingService[];
}

/**
 * Permite a una guardería cliente consultar servicios y solicitar una cita.
 */
@Component({
  selector: 'app-client-grooming-services',
  standalone: true,
  imports: [CommonModule, FormsModule, LucideDynamicIcon, DogAvatarComponent],
  templateUrl: './client-grooming-services.component.html',
  styleUrl: './client-grooming-services.component.scss'
})
export class ClientGroomingServicesComponent implements OnInit {
  readonly searchIcon: LucideIconData = LucideSearch.icon;
  readonly clockIcon: LucideIconData = LucideClock.icon;
  readonly infoIcon: LucideIconData = LucideInfo.icon;
  services: ClientGroomingService[] = [];
  dogs: ClientGroomingDog[] = [];
  searchTerm: string = '';
  dogSearchTerm: string = '';
  selectedService: ClientGroomingService | null = null;
  selectedDogId: number | null = null;
  proposedDate: string = '';
  proposedTime: string = '';
  notes: string = '';
  loading: boolean = true;
  loadingDetail: boolean = false;
  submitInProgress: boolean = false;
  reviewing: boolean = false;
  errorMessage: string = '';
  configurationMessage: string = '';
  hasAccessError: boolean = false;
  successRequest: GroomingRequestDetail | null = null;

  get serviceGroups(): ClientServiceCategory[] {
    const query: string = this.normalizeSearchTerm(this.searchTerm);
    const collator: Intl.Collator = new Intl.Collator('es', { sensitivity: 'base' });

    return GROOMING_SERVICE_CATEGORIES
      .map((category): ClientServiceCategory => ({
        ...category,
        services: this.services
          .filter((service: ClientGroomingService) =>
            this.categoryFor(service) === category.id
            && this.normalizeSearchTerm(service.name).includes(query))
          .sort((first: ClientGroomingService, second: ClientGroomingService) =>
            collator.compare(first.name, second.name))
      }))
      .filter((category: ClientServiceCategory) => category.services.length > 0);
  }

  get filteredDogs(): ClientGroomingDog[] {
    const query: string = this.normalizeSearchTerm(this.dogSearchTerm);
    return this.dogs.filter((dog: ClientGroomingDog) =>
      this.normalizeSearchTerm(dog.name).includes(query));
  }

  get todayDate(): string {
    return this.localDate(new Date());
  }

  get isRequestValid(): boolean {
    return this.selectedService !== null
      && this.selectedDogId !== null
      && Boolean(this.proposedDate)
      && this.notes.length <= 2000;
  }

  get timeSlots(): string[] {
    if (this.selectedService === null) {
      return [];
    }

    const startMinutes: number = this.minutesFromTime(GROOMING_HOURS.start);
    const endMinutes: number = this.minutesFromTime(GROOMING_HOURS.end);
    const lastStartMinutes: number = endMinutes - this.selectedService.durationMinutes;
    const today: boolean = this.proposedDate === this.localDate(new Date());
    const now: Date = new Date();
    const currentMinutes: number = now.getHours() * 60 + now.getMinutes();
    const slots: string[] = [];

    for (let minutes: number = startMinutes; minutes <= lastStartMinutes; minutes += GROOMING_HOURS.stepMinutes) {
      if (!today || minutes > currentMinutes) {
        slots.push(this.formatTime(minutes));
      }
    }
    return slots;
  }

  constructor(
    private readonly authService: AuthService,
    private readonly operationsService: DaycareOperationsService,
    private readonly router: Router,
    private readonly title: Title
  ) {}

  ngOnInit(): void {
    const tomorrow: Date = new Date();
    tomorrow.setDate(tomorrow.getDate() + 1);
    this.proposedDate = this.localDate(tomorrow);
    this.loadData();
  }

  loadData(): void {
    this.loading = true;
    this.errorMessage = '';
    this.configurationMessage = '';
    this.hasAccessError = false;
    this.operationsService.getClientGroomingServices().subscribe({
      next: (services: ClientGroomingService[]) => {
        this.services = services;
        this.operationsService.getClientGroomingDogs().subscribe({
          next: (dogs: ClientGroomingDog[]) => {
            this.dogs = dogs;
            this.loading = false;
          },
          error: (error: HttpErrorResponse) => this.handleError(error)
        });
      },
      error: (error: HttpErrorResponse) => this.handleError(error)
    });
  }

  openService(service: ClientGroomingService): void {
    this.loadingDetail = true;
    this.errorMessage = '';
    this.successRequest = null;
    this.reviewing = false;
    this.operationsService.getClientGroomingService(service.id).subscribe({
      next: (detail: ClientGroomingService) => {
        this.selectedService = detail;
        this.title.setTitle(`Solicitar servicio · ${detail.name}`);
        this.loadingDetail = false;
      },
      error: (error: HttpErrorResponse) => {
        this.loadingDetail = false;
        this.handleError(error);
      }
    });
  }

  closeDetail(): void {
    this.selectedService = null;
    this.reviewing = false;
    this.successRequest = null;
    this.dogSearchTerm = '';
    this.title.setTitle('PawCare Manager');
  }

  beginReview(): void {
    if (this.selectedService === null || this.selectedDogId === null || !this.proposedDate) {
      this.errorMessage = 'Selecciona el perro y una fecha propuesta.';
      return;
    }
    if (this.notes.length > 2000) {
      this.errorMessage = 'Las observaciones no pueden superar 2000 caracteres.';
      return;
    }
    this.errorMessage = '';
    this.reviewing = true;
  }

  cancelReview(): void {
    this.reviewing = false;
  }

  onProposedDateChange(): void {
    if (this.proposedTime && !this.timeSlots.includes(this.proposedTime)) {
      this.proposedTime = '';
    }
  }

  serviceCategoryIcon(service: ClientGroomingService): LucideIconData {
    return getGroomingServiceCategoryIcon(service.name);
  }

  dogPhotoUrl(dogId: number): string {
    return getSharedDogPhotoUrl(dogId);
  }

  confirmRequest(): void {
    if (this.selectedService === null
        || this.selectedDogId === null
        || this.submitInProgress) {
      return;
    }
    this.submitInProgress = true;
    this.errorMessage = '';
    this.operationsService.createClientGroomingRequest({
      serviceId: this.selectedService.id,
      dogId: this.selectedDogId,
      date: this.proposedDate,
      time: this.proposedTime || null,
      notes: this.notes.trim() || null
    }).subscribe({
      next: (request: GroomingRequestDetail) => {
        this.submitInProgress = false;
        this.reviewing = false;
        this.successRequest = request;
      },
      error: (error: HttpErrorResponse) => {
        this.submitInProgress = false;
        this.handleError(error);
        this.reviewing = false;
      }
    });
  }

  dogName(dogId: number | null): string {
    return this.dogs.find(dog => dog.id === dogId)?.name || 'Sin seleccionar';
  }

  formatProposedDate(date: string): string {
    if (!date) {
      return '';
    }
    const parsedDate: Date = new Date(`${date}T00:00:00`);
    return new Intl.DateTimeFormat('es', {
      dateStyle: 'long'
    }).format(parsedDate);
  }

  requestSummary(): string {
    if (this.selectedService === null) {
      return 'Completa los datos para ver el resumen';
    }
    if (this.selectedDogId === null || !this.proposedDate) {
      const partial: string[] = [this.selectedService.name];
      if (this.selectedDogId !== null) {
        partial.push(`para ${this.dogName(this.selectedDogId)}`);
      }
      if (this.proposedDate) {
        partial.push(this.formatProposedDate(this.proposedDate));
      }
      return partial.join(' · ') || 'Completa los datos para ver el resumen';
    }
    return [
      `${this.selectedService.name} para ${this.dogName(this.selectedDogId)}`,
      this.formatProposedDate(this.proposedDate),
      this.proposedTime || 'sin hora preferida',
      `${this.selectedService.durationMinutes} min`
    ].join(' · ');
  }

  logout(): void {
    this.authService.logout();
    void this.router.navigate(['/login']);
  }

  retry(): void {
    this.loadData();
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
    if (error.status === 409) {
      this.configurationMessage = 'Tu cuenta no está vinculada a una guardería cliente activa.';
      return;
    }
    if (error.status === 404) {
      this.errorMessage = 'El servicio o el perro ya no están disponibles.';
      return;
    }
    this.errorMessage = 'No se pudo completar la operación. Inténtalo de nuevo.';
  }

  private localDate(date: Date): string {
    const offset: number = date.getTimezoneOffset() * 60_000;
    return new Date(date.getTime() - offset).toISOString().slice(0, 10);
  }

  private minutesFromTime(time: string): number {
    const [hours, minutes]: number[] = time.split(':').map(Number);
    return hours * 60 + minutes;
  }

  private formatTime(minutes: number): string {
    const hours: string = String(Math.floor(minutes / 60)).padStart(2, '0');
    const remainder: string = String(minutes % 60).padStart(2, '0');
    return `${hours}:${remainder}`;
  }

  private categoryFor(service: ClientGroomingService): GroomingServiceCategoryId {
    return getGroomingServiceCategoryId(service.name);
  }

  private normalizeSearchTerm(value: string): string {
    return value.normalize('NFD').replace(/[\u0300-\u036f]/g, '').toLocaleLowerCase('es').trim();
  }
}
