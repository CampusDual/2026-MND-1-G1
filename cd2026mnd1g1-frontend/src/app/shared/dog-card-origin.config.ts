import { LucideBuilding2, LucideHouse, LucideIconData } from '@lucide/angular';
import { GroomingRequestOrigin } from '../core/operational.models';

export interface DogCardOriginIndicator {
  label: string;
  icon: LucideIconData;
}

const originIndicators: Record<GroomingRequestOrigin, DogCardOriginIndicator> = {
  INTERNA: { label: 'Interna', icon: LucideHouse.icon },
  B2B: { label: 'Guardería cliente', icon: LucideBuilding2.icon }
};

export function getDogCardOriginIndicator(origin: GroomingRequestOrigin): DogCardOriginIndicator {
  return originIndicators[origin];
}

export function getDaycareClientOriginLabel(): string {
  return originIndicators.B2B.label;
}
