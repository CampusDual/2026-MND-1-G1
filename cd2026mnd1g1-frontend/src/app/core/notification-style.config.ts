import {
  LucideBedDouble,
  LucideClipboardCheck,
  LucideFootprints,
  LucideGamepad2,
  LucideIconData,
  LucideNotebookText,
  LucideTriangleAlert,
  LucideUtensils
} from '@lucide/angular';
import {
  DailyRecordType,
  IncidentSeverity,
  TutorNotificationType
} from './operational.models';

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

export const DAILY_ACTIVITY_STYLES: Record<DailyRecordType, NotificationVisualStyle> = {
  COMIDA: {
    icon: LucideUtensils.icon,
    label: 'Comida',
    cssClass: 'activity-record',
    iconClass: 'activity-record-icon',
    backgroundColor: 'var(--brand-light)',
    foregroundColor: 'var(--teal)'
  },
  PASEO: {
    icon: LucideFootprints.icon,
    label: 'Paseo',
    cssClass: 'activity-record',
    iconClass: 'activity-record-icon',
    backgroundColor: 'var(--brand-light)',
    foregroundColor: 'var(--teal)'
  },
  JUEGO: {
    icon: LucideGamepad2.icon,
    label: 'Juego',
    cssClass: 'activity-record',
    iconClass: 'activity-record-icon',
    backgroundColor: 'var(--brand-light)',
    foregroundColor: 'var(--teal)'
  },
  DESCANSO: {
    icon: LucideBedDouble.icon,
    label: 'Descanso',
    cssClass: 'activity-record',
    iconClass: 'activity-record-icon',
    backgroundColor: 'var(--brand-light)',
    foregroundColor: 'var(--teal)'
  },
  OTRO: {
    icon: LucideClipboardCheck.icon,
    label: 'Otro cuidado',
    cssClass: 'activity-record',
    iconClass: 'activity-record-icon',
    backgroundColor: 'var(--brand-light)',
    foregroundColor: 'var(--teal)'
  }
};

export function getDailyActivityStyle(type: DailyRecordType): NotificationVisualStyle {
  return DAILY_ACTIVITY_STYLES[type];
}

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
