import { LucideHouse, LucideIconData, LucideTruck } from '@lucide/angular';
import { GroomingAppointmentLocation } from '../core/operational.models';

export interface DogCardLocationIndicator {
  label: string;
  icon: LucideIconData | null;
  unassigned: boolean;
}

const locationIndicators: Record<GroomingAppointmentLocation, DogCardLocationIndicator> = {
  EN_INSTALACIONES: {
    label: 'En las instalaciones',
    icon: LucideHouse.icon,
    unassigned: false
  },
  DESPLAZADO: {
    label: 'Servicio desplazado',
    icon: LucideTruck.icon,
    unassigned: false
  }
};

export function getDogCardLocationIndicator(
  location: GroomingAppointmentLocation | null
): DogCardLocationIndicator {
  return location === null
    ? { label: 'Sin asignar', icon: null, unassigned: true }
    : locationIndicators[location];
}
