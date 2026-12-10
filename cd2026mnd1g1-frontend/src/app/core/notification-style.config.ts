import {
  LucideIconData,
  LucideNotebookText,
  LucideTriangleAlert
} from '@lucide/angular';
import { IncidentSeverity, TutorNotificationType } from './operational.models';

export interface NotificationVisualStyle {
  icon: LucideIconData;
  label: string;
  cssClass: string;
  iconClass: string;
  backgroundColor: string;
  foregroundColor: string;
}

export const NOTIFICATION_STYLES: Record<TutorNotificationType, NotificationVisualStyle> & {
  severity: Record<IncidentSeverity | 'SIN_ESPECIFICAR', NotificationVisualStyle>;
} = {
  RESUMEN_DIARIO: {
    icon: LucideNotebookText.icon,
    label: 'Resumen del día',
    cssClass: 'notification-summary',
    iconClass: 'notification-summary-icon',
    backgroundColor: 'var(--brand-light)',
    foregroundColor: 'var(--teal)'
  },
  AVISO_INCIDENCIA: {
    icon: LucideTriangleAlert.icon,
    label: 'Incidencia',
    cssClass: 'notification-incident',
    iconClass: 'notification-incident-icon',
    backgroundColor: 'var(--severity-medium-bg)',
    foregroundColor: 'var(--severity-medium-fg)'
  },
  severity: {
    LEVE: {
      icon: LucideTriangleAlert.icon,
      label: 'Leve',
      cssClass: 'severity-low',
      iconClass: 'severity-low-icon',
      backgroundColor: 'var(--severity-low-bg)',
      foregroundColor: 'var(--severity-low-fg)'
    },
    MODERADA: {
      icon: LucideTriangleAlert.icon,
      label: 'Moderada',
      cssClass: 'severity-medium',
      iconClass: 'severity-medium-icon',
      backgroundColor: 'var(--severity-medium-bg)',
      foregroundColor: 'var(--severity-medium-fg)'
    },
    GRAVE: {
      icon: LucideTriangleAlert.icon,
      label: 'Grave',
      cssClass: 'severity-high',
      iconClass: 'severity-high-icon',
      backgroundColor: 'var(--severity-high-bg)',
      foregroundColor: 'var(--severity-high-fg)'
    },
    SIN_ESPECIFICAR: {
      icon: LucideTriangleAlert.icon,
      label: 'Sin gravedad asignada',
      cssClass: 'severity-unknown',
      iconClass: 'severity-unknown-icon',
      backgroundColor: 'var(--page-background)',
      foregroundColor: 'var(--page-secondary-text)'
    }
  }
};

export function getNotificationTypeStyle(type: TutorNotificationType): NotificationVisualStyle {
  return NOTIFICATION_STYLES[type];
}

export function getNotificationSeverityStyle(
  severity: IncidentSeverity | null
): NotificationVisualStyle {
  return severity === null
    ? NOTIFICATION_STYLES.severity.SIN_ESPECIFICAR
    : NOTIFICATION_STYLES.severity[severity];
}
