import { CommonModule } from '@angular/common';
import { HttpErrorResponse } from '@angular/common/http';
import { Component, OnInit } from '@angular/core';
import { FormsModule } from '@angular/forms';
import { Router, RouterLink } from '@angular/router';
import {
  LucideClock,
  LucideDroplets,
  LucideDynamicIcon,
  LucideIconData,
  LucideListChecks,
  LucidePawPrint,
  LucideScissors,
  LucideSearch,
} from '@lucide/angular';
import { AuthService } from '../core/auth.service';
import { DaycareOperationsService } from '../core/daycare-operations.service';
import {
  ClientGroomingDog,
  ClientGroomingService,
  GroomingRequestDetail
} from '../core/operational.models';

type ClientServiceCategoryId = 'bath' | 'cut' | 'hygiene' | 'treatments' | 'other';

interface ClientServiceCategory {
  id: ClientServiceCategoryId;
  title: string;
  icon: LucideIconData;
  services: ClientGroomingService[];
}

const SERVICE_CATEGORY_BY_NAME: Readonly<Record<string, ClientServiceCategoryId>> = {
  'Baño e higiene básica': 'bath',
  'Baño y secado': 'bath',
  'Baño, secado y cepillado': 'bath',
  'Baño medicado (dermatológico)': 'bath',
  'Corte de pelo completo': 'cut',
  'Corte de pelo según raza': 'cut',
  'Corte de higiene (zona íntima, patas y cara)': 'cut',
  'Corte de uñas': 'hygiene',
  'Limpieza de oídos': 'hygiene',
  'Limpieza dental': 'hygiene',
  'Limpieza de glándulas anales': 'hygiene',
  'Hidratación de pelo y almohadillas': 'hygiene',
  'Deslanado (stripping)': 'treatments',
  'Tratamiento antipulgas y garrapatas': 'treatments'
};

const SERVICE_CATEGORIES: ReadonlyArray<Omit<ClientServiceCategory, 'services'>> = [
  { id: 'bath', title: 'Baño', icon: LucideDroplets.icon },
  { id: 'cut', title: 'Corte', icon: LucideScissors.icon },
  { id: 'hygiene', title: 'Higiene y cuidados', icon: LucideListChecks.icon },
  { id: 'treatments', title: 'Tratamientos', icon: LucideListChecks.icon },
  { id: 'other', title: 'Otros', icon: LucidePawPrint.icon }
];

/**
 * Permite a una guardería cliente consultar servicios y solicitar una cita.
 */
@Component({
  selector: 'app-client-grooming-services',
  standalone: true,
  imports: [CommonModule, FormsModule, LucideDynamicIcon],
  templateUrl: './client-grooming-services.component.html',
  styleUrl: './client-grooming-services.component.scss'
})
export class ClientGroomingServicesComponent implements OnInit {
  readonly searchIcon: LucideIconData = LucideSearch.icon;
  readonly clockIcon: LucideIconData = LucideClock.icon;
  services: ClientGroomingService[] = [];
  dogs: ClientGroomingDog[] = [];
  searchTerm: string = '';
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

    return SERVICE_CATEGORIES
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

  constructor(
    private readonly authService: AuthService,
    private readonly operationsService: DaycareOperationsService,
    private readonly router: Router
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

  private categoryFor(service: ClientGroomingService): ClientServiceCategoryId {
    return SERVICE_CATEGORY_BY_NAME[service.name] ?? 'other';
  }

  private normalizeSearchTerm(value: string): string {
    return value.normalize('NFD').replace(/[\u0300-\u036f]/g, '').toLocaleLowerCase('es').trim();
  }
}
