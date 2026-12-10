import { LucideCircleHelp, LucideHouse, LucideIconData, LucideTruck } from '@lucide/angular';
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

export interface DogCardLocationOptions {
  clientCenterName: string | null;
}

export function getDogCardLocationIndicator(
  location: GroomingAppointmentLocation | null,
  options?: DogCardLocationOptions
): DogCardLocationIndicator {
  if (location === null) {
    return options === undefined
      ? { label: 'Sin asignar', icon: null, unassigned: true }
      : { label: 'Lugar por confirmar', icon: LucideCircleHelp.icon, unassigned: true };
  }
  const indicator: DogCardLocationIndicator = locationIndicators[location];
  if (options === undefined) {
    return indicator;
  }
  if (location === 'EN_INSTALACIONES') {
    return { ...indicator, label: 'En PawCare' };
  }
  const centerName: string = options.clientCenterName?.trim() ?? '';
  return centerName.length > 0
    ? { ...indicator, label: `En ${centerName}` }
    : { label: 'Lugar por confirmar', icon: LucideCircleHelp.icon, unassigned: true };
}
