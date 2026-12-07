import { Injectable } from '@angular/core';
import { forkJoin, map, Observable } from 'rxjs';
import {
  ManagerDayServices,
  ManagerGroupCapacity,
  ManagerGroupOccupancy,
  GroomingAppointmentStatus
} from './operational.models';
import { DaycareOperationsService } from './daycare-operations.service';

export interface ManagerDashboardMetrics {
  occupiedPlaces: number;
  totalPlaces: number;
  occupancyPercentage: number;
  dogsInCenter: number;
  dogsYesterday: number;
  groomingAppointments: number;
  pendingGroomingAppointments: number;
  openIncidents: number;
  urgentIncidents: number;
}

interface OccupancyTotals {
  occupiedPlaces: number;
  totalPlaces: number;
}

const demoIncidentMetrics = {
  openIncidents: 3,
  urgentIncidents: 1
};

@Injectable({ providedIn: 'root' })
export class ManagerDashboardService {
  constructor(private readonly operationsService: DaycareOperationsService) {}

  getMetrics(date: Date = new Date()): Observable<ManagerDashboardMetrics> {
    const today: string = this.formatDate(date);
    const yesterdayDate: Date = new Date(date.getFullYear(), date.getMonth(), date.getDate() - 1);
    const yesterday: string = this.formatDate(yesterdayDate);
    const occupancyRequest: Observable<OccupancyTotals> = date.getDay() === 0
      ? this.operationsService.getManagerGroupCapacities().pipe(
        map((capacities: ManagerGroupCapacity[]) => ({
          occupiedPlaces: 0,
          totalPlaces: capacities.reduce(
            (total: number, group: ManagerGroupCapacity) => total + group.capacityMax * 2,
            0
          )
        }))
      )
      : this.operationsService.getManagerOccupancy(today).pipe(
        map((occupancy: ManagerGroupOccupancy[]) => this.sumOccupancy(occupancy))
      );

    return forkJoin({
      occupancy: occupancyRequest,
      todayServices: this.operationsService.getManagerDayServices(today),
      yesterdayServices: this.operationsService.getManagerDayServices(yesterday)
    }).pipe(
      map(({ occupancy, todayServices, yesterdayServices }) => {
        const dogsInCenter: number = this.countUniqueDogs(
          todayServices.daycareServices.filter(
            (service) => service.arrivalAt !== null && service.departureAt === null
          )
        );
        const dogsYesterday: number = this.countUniqueDogs(
          yesterdayServices.daycareServices.filter((service) => service.arrivalAt !== null)
        );
        const pendingStatuses: GroomingAppointmentStatus[] = ['PENDIENTE_ASIGNACION', 'SOLICITADA'];
        const activeGroomingAppointments: ManagerDayServices['groomingServices'] = todayServices.groomingServices
          .filter((appointment) => appointment.status !== 'CANCELADA');
        const pendingGroomingAppointments: number = activeGroomingAppointments
          .filter((appointment) => pendingStatuses.includes(appointment.status))
          .length;

        return {
          ...occupancy,
          occupancyPercentage: occupancy.totalPlaces === 0
            ? 0
            : Math.round(occupancy.occupiedPlaces * 1000 / occupancy.totalPlaces) / 10,
          dogsInCenter,
          dogsYesterday,
          groomingAppointments: activeGroomingAppointments.length,
          pendingGroomingAppointments,
          // TODO: Sustituir estos valores demo por el resumen de incidencias abiertas y graves de gerencia.
          ...demoIncidentMetrics
        };
      })
    );
  }

  private sumOccupancy(groups: ManagerGroupOccupancy[]): OccupancyTotals {
    return groups.reduce(
      (totals: OccupancyTotals, group: ManagerGroupOccupancy) => ({
        occupiedPlaces: totals.occupiedPlaces + group.morningOccupied + group.afternoonOccupied,
        totalPlaces: totals.totalPlaces + group.capacityPerSlot * 2
      }),
      { occupiedPlaces: 0, totalPlaces: 0 }
    );
  }

  private countUniqueDogs(services: ManagerDayServices['daycareServices']): number {
    return new Set(services.map((service) => service.dogId)).size;
  }

  private formatDate(date: Date): string {
    const year: string = String(date.getFullYear());
    const month: string = String(date.getMonth() + 1).padStart(2, '0');
    const day: string = String(date.getDate()).padStart(2, '0');
    return `${year}-${month}-${day}`;
  }
}
