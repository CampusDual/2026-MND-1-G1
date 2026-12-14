import { CommonModule } from '@angular/common';
import { HttpErrorResponse } from '@angular/common/http';
import { Component, OnDestroy, OnInit } from '@angular/core';
import { FormsModule } from '@angular/forms';
import { ActivatedRoute, Router, RouterLink } from '@angular/router';
import { Subscription, forkJoin } from 'rxjs';
import { AuthService } from '../core/auth.service';
import { DaycareOperationsService } from '../core/daycare-operations.service';
import { DateFormatPipe } from '../core/date-format.pipe';
import {
  ManagerCapacityChange,
  ManagerGroupCapacity,
  ManagerGroupOccupancy
} from '../core/operational.models';

/**
 * Permite a gerencia consultar la ocupación y configurar el aforo por grupo.
 */
@Component({
  selector: 'app-manager-capacity',
  standalone: true,
  imports: [CommonModule, FormsModule, DateFormatPipe],
  templateUrl: './manager-capacity.component.html',
  styleUrls: ['./manager-capacity.component.scss']
})
export class ManagerCapacityComponent implements OnInit, OnDestroy {
  private readonly subscriptions: Subscription = new Subscription();

  selectedDate: string = '';
  minimumDate: string = '';
  occupancy: ManagerGroupOccupancy[] = [];
  capacities: ManagerGroupCapacity[] = [];
  changes: ManagerCapacityChange[] = [];
  isLoading: boolean = true;
  isSaving: boolean = false;
  hasAccessError: boolean = false;
  errorMessage: string = '';
  successMessage: string = '';
  editingGroupId: number | null = null;
  capacityInput: number | null = null;
  pendingChange: {
    groupId: number;
    groupName: string;
    previousCapacity: number;
    newCapacity: number;
  } | null = null;

  constructor(
    private readonly authService: AuthService,
    private readonly route: ActivatedRoute,
    private readonly router: Router,
    private readonly operationsService: DaycareOperationsService
  ) {}

  ngOnInit(): void {
    this.minimumDate = this.getTodayDate();
    const queryDate: string | null = this.route.snapshot.queryParamMap.get('date');
    this.selectedDate = queryDate !== null && this.isAllowedDate(queryDate)
      ? queryDate
      : this.getDefaultDate();
    this.loadDashboard();
  }

  ngOnDestroy(): void {
    this.subscriptions.unsubscribe();
  }

  onDateChanged(): void {
    if (!this.isAllowedDate(this.selectedDate)) {
      this.occupancy = [];
      this.errorMessage = 'Selecciona una fecha de hoy o futura que no sea domingo.';
      return;
    }
    this.loadOccupancy();
  }

  loadDashboard(): void {
    this.isLoading = true;
    this.hasAccessError = false;
    this.errorMessage = '';
    this.subscriptions.add(forkJoin({
      occupancy: this.operationsService.getManagerOccupancy(this.selectedDate),
      capacities: this.operationsService.getManagerGroupCapacities(),
      changes: this.operationsService.getManagerCapacityChanges()
    }).subscribe({
      next: (result): void => {
        this.occupancy = result.occupancy;
        this.capacities = result.capacities;
        this.changes = result.changes;
        this.isLoading = false;
      },
      error: (error: HttpErrorResponse): void => this.handleError(error)
    }));
  }

  loadOccupancy(): void {
    this.isLoading = true;
    this.errorMessage = '';
    this.subscriptions.add(this.operationsService.getManagerOccupancy(this.selectedDate).subscribe({
      next: (occupancy: ManagerGroupOccupancy[]): void => {
        this.occupancy = occupancy;
        this.isLoading = false;
      },
      error: (error: HttpErrorResponse): void => this.handleError(error)
    }));
  }

  beginEditing(capacity: ManagerGroupCapacity): void {
    this.editingGroupId = capacity.groupId;
    this.capacityInput = capacity.capacityMax;
    this.pendingChange = null;
    this.successMessage = '';
    this.errorMessage = '';
  }

  previewChange(capacity: ManagerGroupCapacity): void {
    if (this.capacityInput === null
        || !Number.isInteger(this.capacityInput)
        || this.capacityInput <= 0) {
      this.errorMessage = 'El aforo debe ser un número entero positivo.';
      return;
    }
    if (this.capacityInput === capacity.capacityMax) {
      this.pendingChange = null;
      this.errorMessage = 'El límite indicado ya está configurado.';
      return;
    }
    this.pendingChange = {
      groupId: capacity.groupId,
      groupName: capacity.groupName,
      previousCapacity: capacity.capacityMax,
      newCapacity: this.capacityInput
    };
    this.errorMessage = '';
  }

  confirmChange(): void {
    if (this.pendingChange === null || this.isSaving) {
      return;
    }
    this.isSaving = true;
    this.errorMessage = '';
    this.subscriptions.add(this.operationsService.updateManagerGroupCapacity(
      this.pendingChange.groupId,
      this.pendingChange.newCapacity
    ).subscribe({
      next: (): void => {
        this.successMessage = `El aforo de ${this.pendingChange?.groupName ?? 'el grupo'} se ha actualizado.`;
        this.pendingChange = null;
        this.editingGroupId = null;
        this.capacityInput = null;
        this.isSaving = false;
        this.loadDashboard();
      },
      error: (error: HttpErrorResponse): void => {
        this.isSaving = false;
        this.handleError(error);
      }
    }));
  }

  cancelChange(): void {
    this.pendingChange = null;
    this.editingGroupId = null;
    this.capacityInput = null;
    this.errorMessage = '';
  }

  logout(): void {
    this.authService.logout();
    this.router.navigate(['/login']);
  }

  private handleError(error: HttpErrorResponse): void {
    this.isLoading = false;
    if (error.status === 401) {
      const returnUrl: string = this.router.url;
      this.authService.logout();
      this.router.navigate(['/login'], { queryParams: { returnUrl } });
      return;
    }
    if (error.status === 403) {
      this.hasAccessError = true;
      return;
    }
    this.errorMessage = error.status === 400 || error.status === 422
      ? 'La fecha o el límite indicado no son válidos.'
      : error.status === 409
        ? 'La cuenta gerente no tiene un vínculo válido con un centro activo.'
        : 'No se pudo completar la operación. Comprueba la conexión e inténtalo de nuevo.';
  }

  private isAllowedDate(value: string): boolean {
    if (!/^\d{4}-\d{2}-\d{2}$/.test(value)) {
      return false;
    }
    const date: Date = new Date(`${value}T00:00:00Z`);
    return !Number.isNaN(date.getTime())
      && date.toISOString().slice(0, 10) === value
      && value >= this.getTodayDate()
      && date.getUTCDay() !== 0;
  }

  private getDefaultDate(): string {
    const today: string = this.getTodayDate();
    const todayDate: Date = new Date(`${today}T00:00:00Z`);
    if (todayDate.getUTCDay() !== 0) {
      return today;
    }
    todayDate.setUTCDate(todayDate.getUTCDate() + 1);
    return todayDate.toISOString().slice(0, 10);
  }

  private getTodayDate(): string {
    const parts: Intl.DateTimeFormatPart[] = new Intl.DateTimeFormat('en-CA', {
      timeZone: 'Europe/Madrid',
      year: 'numeric',
      month: '2-digit',
      day: '2-digit'
    }).formatToParts(new Date());
    const values: Map<string, string> = new Map(parts.map((part) => [part.type, part.value]));
    return `${values.get('year')}-${values.get('month')}-${values.get('day')}`;
  }
}
