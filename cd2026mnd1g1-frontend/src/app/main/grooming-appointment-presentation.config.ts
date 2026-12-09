import {
  LucideCircleCheck,
  LucideCircleX,
  LucideClock,
  LucideIconData
} from '@lucide/angular';
import { GroomingAppointmentStatus } from '../core/operational.models';

export interface GroomingAppointmentStatusIndicator {
  label: string;
  icon: LucideIconData;
  cssClass: string;
}

const appointmentStatusIndicators: Record<GroomingAppointmentStatus, GroomingAppointmentStatusIndicator> = {
  PENDIENTE_ASIGNACION: {
    label: 'Pendiente de asignación',
    icon: LucideClock.icon,
    cssClass: 'status-pending'
  },
  SOLICITADA: {
    label: 'Solicitada',
    icon: LucideClock.icon,
    cssClass: 'status-requested'
  },
  CONFIRMADA: {
    label: 'Confirmada · asignada',
    icon: LucideCircleCheck.icon,
    cssClass: 'status-confirmed'
  },
  COMPLETADA: {
    label: 'Completada',
    icon: LucideCircleCheck.icon,
    cssClass: 'status-completed'
  },
  CANCELADA: {
    label: 'Cancelada',
    icon: LucideCircleX.icon,
    cssClass: 'status-cancelled'
  }
};

export function getGroomingAppointmentStatusIndicator(
  status: GroomingAppointmentStatus
): GroomingAppointmentStatusIndicator {
  return appointmentStatusIndicators[status];
}
