import {
  LucideChartNoAxesCombined,
  LucideClipboardList,
  LucideDog,
  LucideIconData,
  LucideScissors
} from '@lucide/angular';

export type DashboardMetricKey = 'occupancy' | 'dogs' | 'grooming' | 'incidents';

export interface DashboardCard {
  key: DashboardMetricKey;
  title: string;
  icon: LucideIconData;
  colorClass: string;
}

type DashboardRole = 'GERENTE' | 'RECEPCIONISTA' | 'ADMIN' | 'CUIDADOR' | 'PELUQUERO' | 'TUTOR';

const managerCards: DashboardCard[] = [
  { key: 'occupancy', title: 'Ocupación hoy', icon: LucideChartNoAxesCombined.icon, colorClass: 'teal' },
  { key: 'dogs', title: 'Perros en el centro', icon: LucideDog.icon, colorClass: 'green' },
  { key: 'grooming', title: 'Citas de peluquería', icon: LucideScissors.icon, colorClass: 'blue' },
  { key: 'incidents', title: 'Incidencias abiertas', icon: LucideClipboardList.icon, colorClass: 'amber' }
];

const dashboardCardsByRole: Readonly<Record<DashboardRole, readonly DashboardCard[]>> = {
  GERENTE: managerCards,
  RECEPCIONISTA: [],
  ADMIN: [],
  CUIDADOR: [],
  PELUQUERO: [],
  TUTOR: []
};

export function getDashboardCards(hasRole: (role: string) => boolean): DashboardCard[] {
  const roles: DashboardRole[] = ['GERENTE', 'RECEPCIONISTA', 'ADMIN', 'CUIDADOR', 'PELUQUERO', 'TUTOR'];
  const role: DashboardRole | undefined = roles.find((candidate: DashboardRole) => hasRole(candidate));
  return role ? [...dashboardCardsByRole[role]] : [];
}
