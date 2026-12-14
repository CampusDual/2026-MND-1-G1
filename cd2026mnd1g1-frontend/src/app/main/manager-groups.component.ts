import { CommonModule } from '@angular/common';
import { HttpErrorResponse } from '@angular/common/http';
import { Component, OnDestroy, OnInit } from '@angular/core';
import { FormsModule } from '@angular/forms';
import { Router, RouterLink } from '@angular/router';
import { Observable, Subscription, forkJoin } from 'rxjs';
import { AuthService } from '../core/auth.service';
import { DaycareOperationsService } from '../core/daycare-operations.service';
import { DateFormatPipe } from '../core/date-format.pipe';
import {
  BlockedCommonActivity,
  BlockedCommonActivityRequest,
  DaycareShift,
  ManagerCaregiverOption,
  ManagerDaycareGroup,
  ManagerDaycareGroupRequest
} from '../core/operational.models';

/**
 * Permite a gerencia organizar grupos, cuidadores y actividades comunes bloqueadas.
 */
@Component({
  selector: 'app-manager-groups',
  standalone: true,
  imports: [CommonModule, FormsModule, DateFormatPipe],
  templateUrl: './manager-groups.component.html',
  styleUrls: ['./manager-groups.component.scss']
})
export class ManagerGroupsComponent implements OnInit, OnDestroy {
  private readonly subscriptions: Subscription = new Subscription();
  readonly weekdays: Array<{ value: number; label: string }> = [
    { value: 1, label: 'Lunes' },
    { value: 2, label: 'Martes' },
    { value: 3, label: 'Miércoles' },
    { value: 4, label: 'Jueves' },
    { value: 5, label: 'Viernes' },
    { value: 6, label: 'Sábado' }
  ];

  groups: ManagerDaycareGroup[] = [];
  caregivers: ManagerCaregiverOption[] = [];
  blockedActivities: BlockedCommonActivity[] = [];
  caregiverSelections: Record<number, number | null> = {};
  groupForm: ManagerDaycareGroupRequest = this.emptyGroupForm();
  blockedForm: BlockedCommonActivityRequest = this.emptyBlockedForm();
  editingGroupId: number | null = null;
  editingBlockedActivityId: number | null = null;
  isCreatingGroup: boolean = false;
  isCreatingBlockedActivity: boolean = false;
  pendingGroupSave: {
    groupId: number | null;
    request: ManagerDaycareGroupRequest;
    summary: string;
  } | null = null;
  pendingBlockedSave: {
    slotId: number | null;
    request: BlockedCommonActivityRequest;
    summary: string;
  } | null = null;
  isLoading: boolean = true;
  isSaving: boolean = false;
  hasAccessError: boolean = false;
  errorMessage: string = '';
  successMessage: string = '';

  constructor(
    private readonly authService: AuthService,
    private readonly router: Router,
    private readonly operationsService: DaycareOperationsService
  ) {}

  ngOnInit(): void {
    this.loadDashboard();
  }

  ngOnDestroy(): void {
    this.subscriptions.unsubscribe();
  }

  loadDashboard(): void {
    this.isLoading = true;
    this.hasAccessError = false;
    this.errorMessage = '';
    this.subscriptions.add(forkJoin({
      groups: this.operationsService.getManagerDaycareGroups(),
      caregivers: this.operationsService.getManagerCaregivers(),
      blockedActivities: this.operationsService.getManagerBlockedActivities()
    }).subscribe({
      next: (result): void => {
        this.groups = result.groups;
        this.caregivers = result.caregivers;
        this.blockedActivities = result.blockedActivities;
        this.caregiverSelections = {};
        for (const group of this.groups) {
          this.caregiverSelections[group.groupId] = group.caregiverId;
        }
        this.isLoading = false;
      },
      error: (error: HttpErrorResponse): void => this.handleError(error)
    }));
  }

  beginCreateGroup(): void {
    this.isCreatingGroup = true;
    this.editingGroupId = null;
    this.groupForm = this.emptyGroupForm();
    this.pendingGroupSave = null;
    this.errorMessage = '';
  }

  beginEditGroup(group: ManagerDaycareGroup): void {
    this.isCreatingGroup = false;
    this.editingGroupId = group.groupId;
    this.groupForm = {
      name: group.name,
      room: group.room,
      shift: group.shift ?? 'MANANA',
      daysOfWeek: [...group.daysOfWeek],
      capacityMax: group.capacityMax
    };
    this.pendingGroupSave = null;
    this.errorMessage = '';
  }

  toggleGroupDay(day: number, event: Event): void {
    const checked: boolean = (event.target as HTMLInputElement).checked;
    this.groupForm.daysOfWeek = checked
      ? [...this.groupForm.daysOfWeek, day].sort((first, second) => first - second)
      : this.groupForm.daysOfWeek.filter((selectedDay: number) => selectedDay !== day);
  }

  previewGroupSave(): void {
    const request: ManagerDaycareGroupRequest = {
      ...this.groupForm,
      name: this.groupForm.name.trim(),
      room: this.groupForm.room?.trim() || null,
      daysOfWeek: [...this.groupForm.daysOfWeek].sort((first, second) => first - second)
    };
    if (!request.name || request.name.length > 120 || request.capacityMax <= 0
        || !Number.isInteger(request.capacityMax) || request.daysOfWeek.length === 0) {
      this.errorMessage = 'Indica nombre, al menos un día y un aforo entero positivo.';
      return;
    }
    this.pendingGroupSave = {
      groupId: this.editingGroupId,
      request,
      summary: `${request.name}: ${request.shift.toLowerCase()}, ${this.daysLabel(request.daysOfWeek)}, aforo ${request.capacityMax}`
    };
    this.errorMessage = '';
  }

  confirmGroupSave(): void {
    const pending = this.pendingGroupSave;
    if (pending === null || this.isSaving) {
      return;
    }
    this.isSaving = true;
    const operation = pending.groupId === null
      ? this.operationsService.createManagerDaycareGroup(pending.request)
      : this.operationsService.updateManagerDaycareGroup(pending.groupId, pending.request);
    this.subscriptions.add(operation.subscribe({
      next: (): void => {
        this.successMessage = pending.groupId === null ? 'Grupo creado.' : 'Grupo actualizado.';
        this.pendingGroupSave = null;
        this.editingGroupId = null;
        this.isCreatingGroup = false;
        this.isSaving = false;
        this.loadDashboard();
      },
      error: (error: HttpErrorResponse): void => {
        this.isSaving = false;
        this.handleError(error);
      }
    }));
  }

  cancelGroupEdit(): void {
    this.isCreatingGroup = false;
    this.editingGroupId = null;
    this.pendingGroupSave = null;
    this.groupForm = this.emptyGroupForm();
    this.errorMessage = '';
  }

  assignCaregiver(group: ManagerDaycareGroup): void {
    if (this.isSaving) {
      return;
    }
    const caregiverId: number | null = this.caregiverSelections[group.groupId] ?? null;
    const caregiverName: string = this.caregivers.find(
      (caregiver: ManagerCaregiverOption) => caregiver.caregiverId === caregiverId
    )?.name ?? 'Sin cuidador';
    if (!window.confirm(`¿Confirmas asignar ${caregiverName} a ${group.name}?`)) {
      this.caregiverSelections[group.groupId] = group.caregiverId;
      return;
    }
    this.runOperation(
      this.operationsService.assignManagerGroupCaregiver(group.groupId, caregiverId),
      `Asignación de cuidador actualizada en ${group.name}.`
    );
  }

  deactivateGroup(group: ManagerDaycareGroup): void {
    if (group.active && window.confirm(
      `¿Dar de baja ${group.name}? El historial de reservas y cuidados se conservará.`
    )) {
      this.runOperation(
        this.operationsService.deactivateManagerDaycareGroup(group.groupId),
        `El grupo ${group.name} se ha dado de baja.`
      );
    }
  }

  beginCreateBlockedActivity(): void {
    this.isCreatingBlockedActivity = true;
    this.editingBlockedActivityId = null;
    this.blockedForm = this.emptyBlockedForm();
    this.pendingBlockedSave = null;
    this.errorMessage = '';
  }

  beginEditBlockedActivity(slot: BlockedCommonActivity): void {
    this.isCreatingBlockedActivity = false;
    this.editingBlockedActivityId = slot.id;
    this.blockedForm = {
      daysOfWeek: [...slot.daysOfWeek],
      startTime: slot.startTime,
      endTime: slot.endTime,
      reason: slot.reason
    };
    this.pendingBlockedSave = null;
    this.errorMessage = '';
  }

  toggleBlockedDay(day: number, event: Event): void {
    const checked: boolean = (event.target as HTMLInputElement).checked;
    this.blockedForm.daysOfWeek = checked
      ? [...this.blockedForm.daysOfWeek, day].sort((first, second) => first - second)
      : this.blockedForm.daysOfWeek.filter((selectedDay: number) => selectedDay !== day);
  }

  previewBlockedSave(): void {
    const request: BlockedCommonActivityRequest = {
      ...this.blockedForm,
      daysOfWeek: [...this.blockedForm.daysOfWeek].sort((first, second) => first - second),
      reason: this.blockedForm.reason.trim()
    };
    if (request.daysOfWeek.length === 0 || !request.startTime || !request.endTime
        || request.startTime >= request.endTime || !request.reason || request.reason.length > 300) {
      this.errorMessage = 'Selecciona días, un motivo de hasta 300 caracteres y un intervalo horario válido.';
      return;
    }
    this.pendingBlockedSave = {
      slotId: this.editingBlockedActivityId,
      request,
      summary: `${this.daysLabel(request.daysOfWeek)}, ${request.startTime}–${request.endTime}: ${request.reason}`
    };
    this.errorMessage = '';
  }

  confirmBlockedSave(): void {
    const pending = this.pendingBlockedSave;
    if (pending === null || this.isSaving) {
      return;
    }
    this.isSaving = true;
    const operation = pending.slotId === null
      ? this.operationsService.createManagerBlockedActivity(pending.request)
      : this.operationsService.updateManagerBlockedActivity(pending.slotId, pending.request);
    this.subscriptions.add(operation.subscribe({
      next: (): void => {
        this.successMessage = pending.slotId === null ? 'Franja bloqueada creada.' : 'Franja bloqueada actualizada.';
        this.pendingBlockedSave = null;
        this.editingBlockedActivityId = null;
        this.isCreatingBlockedActivity = false;
        this.isSaving = false;
        this.loadDashboard();
      },
      error: (error: HttpErrorResponse): void => {
        this.isSaving = false;
        this.handleError(error);
      }
    }));
  }

  cancelBlockedEdit(): void {
    this.isCreatingBlockedActivity = false;
    this.editingBlockedActivityId = null;
    this.pendingBlockedSave = null;
    this.blockedForm = this.emptyBlockedForm();
    this.errorMessage = '';
  }

  deactivateBlockedActivity(slot: BlockedCommonActivity): void {
    if (window.confirm(`¿Eliminar el bloqueo “${slot.reason}”? El registro de auditoría se conservará.`)) {
      this.runOperation(
        this.operationsService.deactivateManagerBlockedActivity(slot.id),
        'La franja bloqueada se ha eliminado.'
      );
    }
  }

  daysLabel(days: number[]): string {
    return days.map((day: number) => this.weekdays.find((option) => option.value === day)?.label ?? '')
      .filter((label: string) => label.length > 0)
      .join(', ');
  }

  logout(): void {
    this.authService.logout();
    this.router.navigate(['/login']);
  }

  private runOperation<T>(operation: Observable<T>, successMessage: string): void {
    this.isSaving = true;
    this.errorMessage = '';
    this.subscriptions.add(operation.subscribe({
      next: (): void => {
        this.successMessage = successMessage;
        this.isSaving = false;
        this.loadDashboard();
      },
      error: (error: HttpErrorResponse): void => {
        this.isSaving = false;
        this.handleError(error);
      }
    }));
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
      ? 'Revisa los días, horarios, aforo y longitudes de los campos.'
      : error.status === 404
        ? 'El grupo, cuidador o franja ya no está disponible en este centro.'
        : error.status === 409
          ? 'La operación entra en conflicto con la configuración actual del centro.'
          : 'No se pudo completar la operación. Comprueba la conexión e inténtalo de nuevo.';
  }

  private emptyGroupForm(): ManagerDaycareGroupRequest {
    return { name: '', room: null, shift: 'MANANA', daysOfWeek: [], capacityMax: 1 };
  }

  private emptyBlockedForm(): BlockedCommonActivityRequest {
    return { daysOfWeek: [], startTime: '', endTime: '', reason: '' };
  }
}
