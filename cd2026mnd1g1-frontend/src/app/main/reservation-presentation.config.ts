import {
  LucideCircleCheck,
  LucideClock,
  LucideIconData,
  LucidePawPrint,
  LucideSun,
  LucideSunrise,
  LucideSunset
} from '@lucide/angular';
import {
  ReceptionPresenceStatus,
  ReceptionReservation,
  ReservationModality
} from '../core/operational.models';

export interface PresenceIndicator {
  label: string;
  icon: LucideIconData;
  cssClass: string;
  priority: number;
}

export interface ModalityIndicator {
  label: string;
  icon: LucideIconData | null;
}

const presenceIndicators: Record<ReceptionPresenceStatus, PresenceIndicator> = {
  SIN_ENTRADA_REGISTRADA: {
    label: 'Sin entrada registrada',
    icon: LucideClock.icon,
    cssClass: 'presence-pending',
    priority: 0
  },
  EN_EL_CENTRO: {
    label: 'En el centro',
    icon: LucidePawPrint.icon,
    cssClass: 'presence-in-center',
    priority: 1
  },
  SALIDA_REGISTRADA: {
    label: 'Salida registrada',
    icon: LucideCircleCheck.icon,
    cssClass: 'presence-exited',
    priority: 2
  },
  REGISTRO_INCOHERENTE: {
    label: 'Registro incoherente: salida sin entrada',
    icon: LucideClock.icon,
    cssClass: 'presence-inconsistent',
    priority: 3
  }
};

const modalityIndicators: Partial<Record<ReservationModality, ModalityIndicator>> = {
  DIA_COMPLETO: { label: 'Día completo', icon: LucideSun.icon },
  MANANA: { label: 'Mañana', icon: LucideSunrise.icon },
  TARDE: { label: 'Tarde', icon: LucideSunset.icon },
  MEDIA_JORNADA: { label: 'Media jornada (franja histórica desconocida)', icon: null }
};

const reservationStatusLabels: Record<ReceptionReservation['status'], string> = {
  PENDIENTE: 'Pendiente',
  CONFIRMADA: 'Confirmada',
  EN_CURSO: 'En curso',
  COMPLETADA: 'Completada',
  CANCELADA: 'Cancelada'
};

export function getPresenceIndicator(status: ReceptionPresenceStatus): PresenceIndicator {
  return presenceIndicators[status];
}

export function getPresenceIndicatorForReservation(
  status: ReceptionReservation['status'],
  presenceStatus: ReceptionPresenceStatus
): PresenceIndicator | null {
  return status === 'PENDIENTE' || status === 'CANCELADA'
    ? null
    : getPresenceIndicator(presenceStatus);
}

export function getModalityIndicator(modality: ReservationModality): ModalityIndicator {
  return modalityIndicators[modality] ?? { label: String(modality), icon: null };
}

export function getReservationStatusLabel(status: ReceptionReservation['status']): string {
  return reservationStatusLabels[status];
}
