import { Routes } from '@angular/router';
import { authGuard } from './core/auth.guard';
import { roleGuard } from './core/role.guard';
import { HomeComponent } from './pages/home/home.component';
import { LoginComponent } from './auth/login.component';
import { ItWorksComponent } from './main/it-works.component';
import { ReservationDetailComponent } from './main/reservation-detail.component';
import { TutorsComponent } from './main/tutors.component';
import { DogsComponent } from './main/dogs.component';
import { ReservationCreateComponent } from './main/reservation-create.component';
import { ReceptionArrivalComponent } from './main/reception-arrival.component';
import { ReceptionDepartureComponent } from './main/reception-departure.component';
import { TutorDogsComponent } from './main/tutor-dogs.component';
import { CaregiverDogsComponent } from './main/caregiver-dogs.component';
import { GroomingRequestsComponent } from './main/grooming-requests.component';
import { GroomingRequestDetailComponent } from './main/grooming-request-detail.component';
import { ReceptionGroomingRequestsComponent } from './main/reception-grooming-requests.component';
import { ReceptionGroomingRequestDetailComponent } from './main/reception-grooming-request-detail.component';
import { GroomingRequestAcceptComponent } from './main/grooming-request-accept.component';
import { GroomingAppointmentCreateComponent } from './main/grooming-appointment-create.component';
import { GroomerAgendaComponent } from './main/groomer-agenda.component';
import { GroomerAssignedServicesComponent } from './main/groomer-assigned-services.component';
import { GroomerAssignedServiceDetailComponent } from './main/groomer-assigned-service-detail.component';
import { GroomerDogGroomingProfileComponent } from './main/groomer-dog-grooming-profile.component';
import { ClientGroomingServicesComponent } from './main/client-grooming-services.component';
import { ClientGroomingRequestsComponent } from './main/client-grooming-requests.component';
import { ClientGroomingRequestDetailComponent } from './main/client-grooming-request-detail.component';
import { ClientGroomingNotificationsComponent } from './main/client-grooming-notifications.component';
import { ClientGroomingServiceTrackingComponent } from './main/client-grooming-service-tracking.component';
import { TutorDailySummariesComponent } from './main/tutor-daily-summaries.component';
import { TutorReservationsComponent } from './main/tutor-reservations.component';
import { TutorNotificationsComponent } from './main/tutor-notifications.component';
import { ManagerCapacityComponent } from './main/manager-capacity.component';
import { ManagerGroupsComponent } from './main/manager-groups.component';
import { ManagerDailyOperationsComponent } from './main/manager-daily-operations.component';
import { TutorProfileComponent } from './main/tutor-profile.component';

const receptionRoles: string[] = ['RECEPCIONISTA', 'ADMIN', 'GERENTE'];

export const routes: Routes = [
	{ path: '', component: HomeComponent, pathMatch: 'full' },
	{ path: 'login', component: LoginComponent },
	{ path: 'mis-perros-hoy', component: CaregiverDogsComponent, canActivate: [authGuard, roleGuard], data: { roles: ['CUIDADOR'] } },
	{ path: 'servicios-peluqueria', component: ClientGroomingServicesComponent, canActivate: [authGuard, roleGuard], data: { roles: ['TUTOR'], clientB2b: true } },
	{ path: 'mis-solicitudes', component: ClientGroomingRequestsComponent, canActivate: [authGuard, roleGuard], data: { roles: ['TUTOR'], clientB2b: true } },
	{ path: 'mis-solicitudes/:id', component: ClientGroomingRequestDetailComponent, canActivate: [authGuard, roleGuard], data: { roles: ['TUTOR'], clientB2b: true } },
	{ path: 'guarderia-cliente/servicios-seguimiento', component: ClientGroomingServiceTrackingComponent, canActivate: [authGuard, roleGuard], data: { roles: ['TUTOR'], clientB2b: true } },
	{ path: 'guarderia-cliente/servicios-seguimiento/:id', component: ClientGroomingServiceTrackingComponent, canActivate: [authGuard, roleGuard], data: { roles: ['TUTOR'], clientB2b: true } },
	{ path: 'guarderia-cliente/notificaciones', component: ClientGroomingNotificationsComponent, canActivate: [authGuard, roleGuard], data: { roles: ['TUTOR'], clientB2b: true } },
	{ path: 'guarderia-cliente/notificaciones/:id', component: ClientGroomingNotificationsComponent, canActivate: [authGuard, roleGuard], data: { roles: ['TUTOR'], clientB2b: true } },
	{ path: 'mis-perros-hoy/:reservationId', component: CaregiverDogsComponent, canActivate: [authGuard, roleGuard], data: { roles: ['CUIDADOR'] } },
	{ path: 'mis-reservas/:id', component: TutorReservationsComponent, canActivate: [authGuard, roleGuard], data: { roles: ['TUTOR'] } },
	{ path: 'mis-reservas', component: TutorReservationsComponent, canActivate: [authGuard, roleGuard], data: { roles: ['TUTOR'] } },
	{ path: 'mis-datos', component: TutorProfileComponent, canActivate: [authGuard, roleGuard], data: { roles: ['TUTOR'] } },
	{ path: 'mis-perros/nuevo', component: TutorDogsComponent, canActivate: [authGuard, roleGuard], data: { roles: ['TUTOR'] } },
	{ path: 'mis-perros/:id/editar', component: TutorDogsComponent, canActivate: [authGuard, roleGuard], data: { roles: ['TUTOR'] } },
	{ path: 'mis-perros/:dogId/resumenes/:summaryId', component: TutorDailySummariesComponent, canActivate: [authGuard, roleGuard], data: { roles: ['TUTOR'] } },
	{ path: 'mis-perros/:dogId/resumenes', component: TutorDailySummariesComponent, canActivate: [authGuard, roleGuard], data: { roles: ['TUTOR'] } },
	{ path: 'notificaciones/incidencias/:incidentId', component: TutorNotificationsComponent, canActivate: [authGuard, roleGuard], data: { roles: ['TUTOR'] } },
	{ path: 'notificaciones', component: TutorNotificationsComponent, canActivate: [authGuard, roleGuard], data: { roles: ['TUTOR'] } },
	{ path: 'mis-perros', component: TutorDogsComponent, canActivate: [authGuard, roleGuard], data: { roles: ['TUTOR'] } },
	{ path: 'mis-perros/:id', component: TutorDogsComponent, canActivate: [authGuard, roleGuard], data: { roles: ['TUTOR'] } },
	{ path: 'tablero-diario/reservas/:id/entrada', component: ReceptionArrivalComponent, canActivate: [authGuard, roleGuard], data: { roles: receptionRoles } },
	{ path: 'tablero-diario/reservas/:id/salida', component: ReceptionDepartureComponent, canActivate: [authGuard, roleGuard], data: { roles: receptionRoles } },
	{ path: 'solicitudes-peluqueria/:id/aceptar', component: GroomingRequestAcceptComponent, canActivate: [authGuard, roleGuard], data: { roles: ['RECEPCIONISTA'] } },
	{ path: 'solicitudes-peluqueria/:id', component: ReceptionGroomingRequestDetailComponent, canActivate: [authGuard, roleGuard], data: { roles: receptionRoles } },
	{ path: 'solicitudes-peluqueria', component: ReceptionGroomingRequestsComponent, canActivate: [authGuard, roleGuard], data: { roles: receptionRoles } },
	{ path: 'citas-peluqueria/nueva', component: GroomingAppointmentCreateComponent, canActivate: [authGuard, roleGuard], data: { roles: ['RECEPCIONISTA'] } },
	{ path: 'agenda-peluqueros', component: GroomerAgendaComponent, canActivate: [authGuard, roleGuard], data: { roles: ['RECEPCIONISTA'] } },
	{ path: 'mis-servicios', component: GroomerAssignedServicesComponent, canActivate: [authGuard, roleGuard], data: { roles: ['PELUQUERO'] } },
	{ path: 'mis-servicios/:id/ficha', component: GroomerDogGroomingProfileComponent, canActivate: [authGuard, roleGuard], data: { roles: ['PELUQUERO'] } },
	{ path: 'mis-servicios/:id', component: GroomerAssignedServiceDetailComponent, canActivate: [authGuard, roleGuard], data: { roles: ['PELUQUERO'] } },
	{ path: 'citas-peluqueria/:id', component: GroomingRequestDetailComponent, canActivate: [authGuard, roleGuard], data: { roles: receptionRoles } },
	{ path: 'citas-peluqueria', component: GroomingRequestsComponent, canActivate: [authGuard, roleGuard], data: { roles: receptionRoles } },
	{ path: 'tablero-diario/reservas/:id', component: ReservationDetailComponent, canActivate: [authGuard, roleGuard], data: { roles: receptionRoles } },
	{ path: 'reservas/nueva', component: ReservationCreateComponent, canActivate: [authGuard, roleGuard], data: { roles: receptionRoles } },
	{ path: 'tablero-diario', component: ItWorksComponent, canActivate: [authGuard, roleGuard], data: { roles: receptionRoles } },
	{ path: 'gerente/ocupacion-aforo', component: ManagerCapacityComponent, canActivate: [authGuard, roleGuard], data: { roles: ['GERENTE'] } },
	{ path: 'gerente/turnos-grupos', component: ManagerGroupsComponent, canActivate: [authGuard, roleGuard], data: { roles: ['GERENTE'] } },
	{ path: 'gerente/agendas-servicios', component: ManagerDailyOperationsComponent, canActivate: [authGuard, roleGuard], data: { roles: ['GERENTE'] } },
	{ path: 'tutores', component: TutorsComponent, canActivate: [authGuard, roleGuard], data: { screen: 'list', roles: receptionRoles } },
	{ path: 'tutores/nuevo', component: TutorsComponent, canActivate: [authGuard, roleGuard], data: { screen: 'create', roles: receptionRoles } },
	{ path: 'tutores/:id/editar', component: TutorsComponent, canActivate: [authGuard, roleGuard], data: { screen: 'edit', roles: receptionRoles } },
	{ path: 'tutores/:id', component: TutorsComponent, canActivate: [authGuard, roleGuard], data: { screen: 'detail', roles: receptionRoles } },
	{ path: 'perros', component: DogsComponent, canActivate: [authGuard, roleGuard], data: { screen: 'list', roles: receptionRoles } },
	{ path: 'perros/nuevo', component: DogsComponent, canActivate: [authGuard, roleGuard], data: { screen: 'create', roles: receptionRoles } },
	{ path: 'perros/:id/editar', component: DogsComponent, canActivate: [authGuard, roleGuard], data: { screen: 'edit', roles: receptionRoles } },
	{ path: 'perros/:id', component: DogsComponent, canActivate: [authGuard, roleGuard], data: { screen: 'detail', roles: receptionRoles } },
	{ path: '**', redirectTo: 'login' }
];
