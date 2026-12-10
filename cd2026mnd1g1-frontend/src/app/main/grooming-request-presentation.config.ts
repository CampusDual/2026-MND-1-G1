import { LucideCircleCheck, LucideCircleX, LucideClock, LucideIconData } from '@lucide/angular';
import { GroomingRequestStatus } from '../core/operational.models';

export interface GroomingRequestStatusIndicator {
  icon: LucideIconData;
  cssClass: string;
}

const requestStatusIndicators: Record<GroomingRequestStatus, GroomingRequestStatusIndicator> = {
  SOLICITADA: { icon: LucideClock.icon, cssClass: 'status-pending' },
  CONFIRMADA: { icon: LucideCircleCheck.icon, cssClass: 'status-confirmed' },
  RECHAZADA: { icon: LucideCircleX.icon, cssClass: 'status-rejected' },
  COMPLETADA: { icon: LucideCircleCheck.icon, cssClass: 'status-completed' },
  CANCELADA: { icon: LucideCircleX.icon, cssClass: 'status-cancelled' }
};

export function getGroomingRequestStatusIndicator(
  status: GroomingRequestStatus
): GroomingRequestStatusIndicator {
  return requestStatusIndicators[status];
}
