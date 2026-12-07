import {
  LucideCalendarCheck,
  LucideCalendarDays,
  LucideCalendarPlus,
  LucideChartNoAxesCombined,
  LucideClipboardList,
  LucideDog,
  LucideIconData,
  LucideListChecks,
  LucidePawPrint,
  LucideScissors,
  LucideUserRound,
  LucideUsers,
  LucideUsersRound,
  LucideBell
} from '@lucide/angular';

export interface NavigationModule {
  label: string;
  route: string;
  icon: LucideIconData;
  exact?: boolean;
  excludedRoutes?: string[];
  notifications?: boolean;
}

const receptionModules: NavigationModule[] = [
  { label: 'Reservas', route: '/tablero-diario', icon: LucideCalendarDays.icon },
  { label: 'Tutores', route: '/tutores', icon: LucideUsers.icon },
  { label: 'Perros', route: '/perros', icon: LucideDog.icon },
  { label: 'Solicitudes de peluquería', route: '/solicitudes-peluqueria', icon: LucideClipboardList.icon },
  {
    label: 'Citas de peluquería',
    route: '/citas-peluqueria',
    icon: LucideScissors.icon,
    excludedRoutes: ['/citas-peluqueria/nueva']
  }
];

const managerModules: NavigationModule[] = [
  { label: 'Ocupación y aforo', route: '/gerente/ocupacion-aforo', icon: LucideChartNoAxesCombined.icon },
  { label: 'Turnos y grupos', route: '/gerente/turnos-grupos', icon: LucideUsersRound.icon },
  { label: 'Agendas y servicios del día', route: '/gerente/agendas-servicios', icon: LucideCalendarCheck.icon }
];

const receptionAppointmentModule: NavigationModule = {
  label: 'Crear cita de peluquería',
  route: '/citas-peluqueria/nueva',
  icon: LucideCalendarPlus.icon,
  exact: true
};

const tutorModules: NavigationModule[] = [
  { label: 'Mis perros', route: '/mis-perros', icon: LucideDog.icon },
  { label: 'Mis reservas', route: '/mis-reservas', icon: LucideCalendarDays.icon },
  { label: 'Mis datos', route: '/mis-datos', icon: LucideUserRound.icon },
  { label: 'Notificaciones', route: '/notificaciones', icon: LucideBell.icon, notifications: true }
];

const clientModules: NavigationModule[] = [
  { label: 'Servicios disponibles', route: '/servicios-peluqueria', icon: LucideScissors.icon },
  { label: 'Mis solicitudes', route: '/mis-solicitudes', icon: LucideClipboardList.icon },
  {
    label: 'Servicios confirmados y finalizados',
    route: '/guarderia-cliente/servicios-seguimiento',
    icon: LucideListChecks.icon
  },
  {
    label: 'Notificaciones',
    route: '/guarderia-cliente/notificaciones',
    icon: LucideBell.icon,
    notifications: true
  }
];

export function getNavigationModules(
  hasRole: (role: string) => boolean,
  isClientDaycare: boolean
): NavigationModule[] {
  if (hasRole('TUTOR')) {
    return isClientDaycare ? clientModules : tutorModules;
  }
  if (hasRole('CUIDADOR')) {
    return [{ label: 'Mis perros de hoy', route: '/mis-perros-hoy', icon: LucidePawPrint.icon }];
  }
  if (hasRole('PELUQUERO')) {
    return [{ label: 'Mis servicios', route: '/mis-servicios', icon: LucideScissors.icon }];
  }
  if (hasRole('RECEPCIONISTA') || hasRole('ADMIN') || hasRole('GERENTE')) {
    const modules: NavigationModule[] = [...receptionModules];
    if (hasRole('GERENTE')) {
      modules.push(...managerModules);
    }
    if (hasRole('RECEPCIONISTA')) {
      modules.push(receptionAppointmentModule);
    }
    return modules;
  }
  return [];
}

export function getPanelTitle(
  hasRole: (role: string) => boolean,
  isClientDaycare: boolean
): string {
  if (hasRole('TUTOR')) {
    return isClientDaycare ? 'Guardería cliente' : 'Portal tutor';
  }
  if (hasRole('CUIDADOR')) {
    return 'Cuidado';
  }
  if (hasRole('PELUQUERO')) {
    return 'Peluquería';
  }
  if (hasRole('GERENTE')) {
    return 'Panel de gerencia';
  }
  return 'Tablero de recepción';
}
