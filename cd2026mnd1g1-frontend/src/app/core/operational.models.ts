export type CheckRecordType = 'ENTRADA' | 'SALIDA';
export type DailyRecordType = 'COMIDA' | 'PASEO' | 'JUEGO' | 'DESCANSO' | 'OTRO';
export type IncidentSeverity = 'LEVE' | 'MODERADA' | 'GRAVE';
export type IncidentNotificationPreference = 'NOTIFICACION' | 'NADA' | 'LLAMADA';
export type TutorNotificationType = 'RESUMEN_DIARIO' | 'AVISO_INCIDENCIA';
export type ReservationModality = 'DIA_COMPLETO' | 'MEDIA_JORNADA' | 'MANANA' | 'TARDE';
export type ReservationBookingModality = 'DIA_COMPLETO' | 'MANANA' | 'TARDE';
export type ReservationStatus = 'PENDIENTE' | 'CONFIRMADA' | 'EN_CURSO' | 'COMPLETADA' | 'CANCELADA';

export interface Allergy {
  id: number;
  description: string;
}

export interface Medication {
  id: number;
  medication: string;
  dosage: string | null;
  instructions: string;
  declaredByTutor: boolean;
}

export interface Incompatibility {
  id: number;
  incompatibleDogId: number;
  incompatibleDogName: string;
  reason: string | null;
}

export interface DailyDog {
  id: number;
  name: string;
  breed: string | null;
  size: 'PEQUENO' | 'MEDIANO' | 'GRANDE';
  birthDate: string | null;
  allergies: Allergy[];
  medications: Medication[];
  incompatibilities: Incompatibility[];
}

export interface GroupOccupancy {
  groupId: number;
  occupied: number;
  capacityMax: number;
}

export interface DailyReservation {
  id: number;
  date: string;
  modality: ReservationModality;
  status: 'PENDIENTE' | 'CONFIRMADA' | 'EN_CURSO' | 'COMPLETADA' | 'CANCELADA';
  dog: DailyDog;
  groupOccupancy: GroupOccupancy | null;
}

export interface CheckRecordRequest {
  type: CheckRecordType;
  petCondition?: string;
  observations?: string;
}

export interface DailyRecordRequest {
  type: DailyRecordType;
  notes?: string;
}

export interface DailyRecord {
  id: number;
  reservationId: number;
  type: DailyRecordType;
  dateTime: string;
  notes: string | null;
}

export interface CaregiverDailySummary {
  id: number;
  reservationId: number;
  text: string;
  status: 'PUBLICADO';
  publishedAt: string;
}

export interface Incident {
  id: number;
  reservationId: number;
  severity: IncidentSeverity;
  description: string;
  dateTime: string;
}

export interface IncidentRequest {
  severity: IncidentSeverity;
  description: string;
}

export interface ReservationGroup {
  id: number | null;
  label: string;
  occupancy: GroupOccupancy | null;
  reservations: DailyReservation[];
}

export type ReceptionPresenceStatus =
  | 'SIN_ENTRADA_REGISTRADA'
  | 'EN_EL_CENTRO'
  | 'SALIDA_REGISTRADA'
  | 'REGISTRO_INCOHERENTE';

export interface ReceptionReservation {
  id: number;
  date: string;
  modality: ReservationModality;
  status: 'PENDIENTE' | 'CONFIRMADA' | 'EN_CURSO' | 'COMPLETADA' | 'CANCELADA';
  dogId: number;
  dogName: string;
  tutorName: string | null;
  presenceStatus: ReceptionPresenceStatus;
  groupName: string | null;
  groupRoom: string | null;
  caregiverName: string | null;
}

export interface ReceptionReservationPage {
  items: ReceptionReservation[];
  page: number;
  size: number;
  totalElements: number;
  totalPages: number;
}

export type GroomingRequestOrigin = 'INTERNA' | 'B2B';
export type GroomingRequestStatus = 'SOLICITADA' | 'CONFIRMADA' | 'RECHAZADA' | 'COMPLETADA' | 'CANCELADA';
export type GroomingAppointmentStatus =
  | 'PENDIENTE_ASIGNACION'
  | 'SOLICITADA'
  | 'CONFIRMADA'
  | 'COMPLETADA'
  | 'CANCELADA';
export type GroomingAppointmentLocation = 'EN_INSTALACIONES' | 'DESPLAZADO';

export interface GroomingRequest {
  id: number;
  dogId: number;
  dogName: string;
  customerName: string | null;
  serviceNames: string[];
  requestedDate: string;
  requestedTime: string | null;
  status: GroomingRequestStatus;
  origin: GroomingRequestOrigin;
}

export interface GroomingRequestPage {
  items: GroomingRequest[];
  page: number;
  size: number;
  totalElements: number;
  totalPages: number;
}

export interface GroomingRequestDetail extends GroomingRequest {
  notes: string | null;
}

export interface GroomingAppointment {
  id: number;
  dogId: number;
  dogName: string;
  customerName: string | null;
  serviceNames: string[];
  date: string;
  time: string;
  durationMinutes: number;
  location: GroomingAppointmentLocation | null;
  groomerId: number | null;
  groomerName: string | null;
  status: GroomingAppointmentStatus;
  origin: GroomingRequestOrigin;
}

export interface GroomingAppointmentPage {
  items: GroomingAppointment[];
  page: number;
  size: number;
  totalElements: number;
  totalPages: number;
}

export interface GroomingAppointmentDetail extends GroomingAppointment {
  dog: ReceptionDog;
  notes: string | null;
  cancellationReason: string | null;
}

export interface RescheduleGroomingAppointmentRequest {
  date: string;
  time: string;
}

export interface CancelGroomingAppointmentRequest {
  reason: string;
}

export interface AssignGroomingAppointmentRequest {
  groomerId: number;
  location: GroomingAppointmentLocation;
  date: string;
  time: string;
}

export interface GroomerOption {
  id: number;
  name: string;
}

export interface GroomerAgenda {
  groomerId: number;
  groomerName: string;
  date: string;
  appointments: GroomingAppointment[];
}

export interface GroomerAssignedService {
  id: number;
  dogId: number;
  dogName: string;
  tutorName: string | null;
  customerCenterName: string | null;
  serviceNames: string[];
  date: string;
  time: string;
  durationMinutes: number;
  location: GroomingAppointmentLocation | null;
  status: GroomingAppointmentStatus;
  origin: GroomingRequestOrigin;
}

export interface GroomerAssignedServiceDetail extends GroomerAssignedService {
  notes: string | null;
  completionObservations: string | null;
  completedAt: string | null;
  previousObservations: GroomerPreviousServiceObservation[];
}

export interface GroomerPreviousServiceObservation {
  appointmentId: number;
  serviceNames: string[];
  date: string;
  observations: string;
}

export interface GroomingServiceCompletionRequest {
  observations: string | null;
}

export interface GroomingServiceCompletion {
  appointmentId: number;
  dogName: string;
  serviceNames: string[];
  completedAt: string;
  observations: string | null;
  status: 'COMPLETADA';
}

export interface ClientGroomingService {
  id: number;
  name: string;
  durationMinutes: number;
  price: number | null;
}

export interface ClientGroomingServicePrice {
  serviceName: string;
  price: number | null;
}

export interface ClientGroomingDog {
  id: number;
  name: string;
}

export interface ClientGroomingRequest {
  id: number;
  createdAt: string;
  dogId: number;
  dogName: string;
  serviceNames: string[];
  servicePrices: ClientGroomingServicePrice[];
  status: GroomingRequestStatus;
  appointmentCreated: boolean;
  location: GroomingAppointmentLocation | null;
}

export interface ClientGroomingAppointment {
  date: string;
  time: string;
  status: GroomingAppointmentStatus;
  location: GroomingAppointmentLocation | null;
}

export interface ClientGroomingRequestDetail extends ClientGroomingRequest {
  requestedDate: string;
  requestedTime: string | null;
  notes: string | null;
  appointments: ClientGroomingAppointment[];
}

export interface ClientGroomingTrackedService {
  id: number;
  dogId: number;
  dogName: string;
  serviceNames: string[];
  scheduledAt: string;
  completedAt: string | null;
  location: GroomingAppointmentLocation | null;
  status: 'CONFIRMADA' | 'COMPLETADA';
}

export type ClientGroomingNotificationType = 'CONFIRMACION' | 'RECHAZO';

export interface ClientGroomingNotificationCount {
  unreadCount: number;
}

export interface ClientGroomingNotification {
  id: number;
  occurredAt: string;
  type: ClientGroomingNotificationType;
  dogId: number | null;
  dogName: string | null;
  serviceNames: string[];
  servicePrices: ClientGroomingServicePrice[];
  read: boolean;
  location: GroomingAppointmentLocation | null;
}

export interface ClientGroomingNotificationDetail extends ClientGroomingNotification {
  requestId: number;
  resultStatus: 'CONFIRMADA' | 'RECHAZADA';
  appointments: ClientGroomingAppointment[];
}

export interface CreateClientGroomingRequest {
  serviceId: number;
  dogId: number;
  date: string;
  time: string | null;
  notes: string | null;
}

export interface GroomerDogGroomingProfile {
  dogName: string;
  coatType: string | null;
  notes: string | null;
  temperament: string | null;
}

export interface GroomingDogOption {
  id: number;
  name: string;
  tutorName: string | null;
}

export interface GroomingDogOptionPage {
  items: GroomingDogOption[];
  page: number;
  size: number;
  totalElements: number;
  totalPages: number;
}

export interface GroomingServiceOption {
  id: number;
  name: string;
  durationMinutes: number;
}

export interface CreateGroomingAppointmentRequest {
  dogId: number;
  serviceId: number;
  date: string;
  time: string;
  notes: string | null;
}

export interface CreateGroomingAppointmentFromRequest {
  date: string;
  time: string;
  notes: string | null;
}

export interface ReceptionDog {
  id: number;
  name: string;
  breed: string | null;
  size: 'PEQUENO' | 'MEDIANO' | 'GRANDE';
  birthDate: string | null;
  temperament: string | null;
  feedingInstructions: string | null;
  informationDeclaredByTutor: boolean;
  feedingDeclaredByTutor: boolean;
  temperamentDeclaredByTutor: boolean;
  allergies: { description: string; declaredByTutor: boolean }[];
  medications: Medication[];
}

export interface ReceptionTutor {
  name: string;
  phone: string;
}

export interface ReceptionPresence {
  status: ReceptionPresenceStatus;
  lastEntryAt: string | null;
  entryPetCondition: string | null;
  entryObservations: string | null;
  entryResponsible: string | null;
  lastExitAt: string | null;
  exitResponsible: string | null;
  collectorType: 'TUTOR' | 'PERSONA_AUTORIZADA' | null;
  collectorName: string | null;
  exitObservations: string | null;
  inconsistent: boolean;
}

export interface ReceptionReservationDetail {
  id: number;
  date: string;
  modality: ReservationModality;
  status: 'PENDIENTE' | 'CONFIRMADA' | 'EN_CURSO' | 'COMPLETADA' | 'CANCELADA';
  groupName: string | null;
  groupRoom: string | null;
  caregiverName: string | null;
  dog: ReceptionDog;
  tutor: ReceptionTutor | null;
  presence: ReceptionPresence;
}

export interface ReceptionArrivalRequest {
  observations: string | null;
}

export interface ReceptionArrivalResult {
  id: number;
  reservationId: number;
  type: 'ENTRADA';
  dateTime: string;
  observations: string | null;
  reservationStatus: string;
}

export interface AuthorizedPerson {
  id: number;
  name: string;
  phone: string;
}

export interface ReceptionDepartureData {
  reservationId: number;
  date: string;
  modality: ReservationModality;
  reservationStatus: 'PENDIENTE' | 'CONFIRMADA' | 'EN_CURSO' | 'COMPLETADA' | 'CANCELADA';
  dogName: string;
  tutorId: number | null;
  tutorName: string | null;
  entryAt: string | null;
  entryObservations: string | null;
  presenceStatus: ReceptionPresenceStatus;
  authorizedPersons: AuthorizedPerson[];
}

export interface ReceptionDepartureRequest {
  collectorType: 'TUTOR' | 'PERSONA_AUTORIZADA';
  authorizedPersonId: number | null;
  observations: string | null;
}

export interface ReceptionDepartureResult {
  id: number;
  reservationId: number;
  type: 'SALIDA';
  dateTime: string;
  observations: string | null;
  reservationStatus: string;
  collectorType: 'TUTOR' | 'PERSONA_AUTORIZADA';
  collectorName: string;
}

export interface ReceptionGroupOption {
  id: number;
  name: string;
  capacityPerSlot: number;
}

export interface ReceptionAvailability {
  date: string;
  groupId: number;
  groupName: string;
  capacityPerSlot: number;
  morningOccupied: number;
  morningRemaining: number;
  afternoonOccupied: number;
  afternoonRemaining: number;
}

export interface ManagerGroupCapacity {
  groupId: number;
  groupName: string;
  capacityMax: number;
}

export interface ManagerGroupOccupancy {
  date: string;
  groupId: number;
  groupName: string;
  capacityPerSlot: number;
  morningOccupied: number;
  morningRemaining: number;
  morningOccupancyPercent: number;
  afternoonOccupied: number;
  afternoonRemaining: number;
  afternoonOccupancyPercent: number;
}

export interface ManagerCapacityChange {
  id: number;
  groupId: number;
  groupName: string;
  previousCapacity: number;
  newCapacity: number;
  changedBy: string;
  changedAt: string;
}

export type DaycareShift = 'MANANA' | 'TARDE';

export interface ManagerDaycareGroup {
  groupId: number;
  name: string;
  room: string | null;
  shift: DaycareShift | null;
  daysOfWeek: number[];
  capacityMax: number;
  caregiverId: number | null;
  caregiverName: string | null;
  active: boolean;
}

export interface ManagerCaregiverOption {
  caregiverId: number;
  name: string;
  groupId: number | null;
  groupName: string | null;
}

export interface ManagerDaycareGroupRequest {
  name: string;
  room: string | null;
  shift: DaycareShift;
  daysOfWeek: number[];
  capacityMax: number;
}

export interface BlockedCommonActivity {
  id: number;
  daysOfWeek: number[];
  startTime: string;
  endTime: string;
  reason: string;
}

export interface BlockedCommonActivityRequest {
  daysOfWeek: number[];
  startTime: string;
  endTime: string;
  reason: string;
}

export type ManagerProfessionalRole = 'CUIDADOR' | 'PELUQUERO';

export interface ManagerProfessionalOption {
  id: number;
  name: string;
  role: ManagerProfessionalRole;
  groupId: number | null;
  groupName: string | null;
  shift: DaycareShift | null;
  workDays: number[];
}

export interface ManagerBlockedActivity {
  id: number;
  reason: string;
  startTime: string;
  endTime: string;
}

export interface ManagerCareEvent {
  type: string;
  occurredAt: string;
}

export interface ManagerDaycareService {
  reservationId: number;
  dogId: number;
  dogName: string;
  date: string;
  modality: ReservationModality;
  status: ReservationStatus;
  groupId: number | null;
  groupName: string | null;
  caregiverId: number | null;
  caregiverName: string | null;
  shift: DaycareShift | null;
  workDays: number[];
  arrivalAt: string | null;
  departureAt: string | null;
  careEvents: ManagerCareEvent[];
}

export interface ManagerGroomingService {
  appointmentId: number;
  dogId: number;
  dogName: string;
  groomerId: number | null;
  groomerName: string | null;
  date: string;
  time: string;
  durationMinutes: number;
  serviceNames: string[];
  location: string | null;
  status: GroomingAppointmentStatus;
  origin: 'GUARDERIA_INTERNA' | 'GUARDERIA_CLIENTE_B2B';
  completedAt: string | null;
  observations: string | null;
}

export interface ManagerProfessionalAgenda {
  professionalId: number;
  professionalName: string;
  role: ManagerProfessionalRole;
  date: string;
  groupId: number | null;
  groupName: string | null;
  shift: DaycareShift | null;
  workDays: number[];
  daycareServices: ManagerDaycareService[];
  groomingServices: ManagerGroomingService[];
  blockedActivities: ManagerBlockedActivity[];
}

export interface ManagerDayServices {
  date: string;
  daycareServices: ManagerDaycareService[];
  groomingServices: ManagerGroomingService[];
}

export interface ManagerIncidentSummary {
  total: number;
  leves: number;
  moderadas: number;
  graves: number;
}

export interface ReceptionReservationCreateRequest {
  dogId: number;
  groupId: number;
  date: string;
  modality: ReservationBookingModality;
}

export interface ReceptionReservationCreated {
  id: number;
  date: string;
  modality: ReservationBookingModality;
  status: 'CONFIRMADA';
  dogId: number;
  dogName: string;
  groupId: number;
  groupName: string;
}

export interface Tutor {
  id: number;
  firstName: string;
  lastName: string;
  nationalId: string;
  phone: string;
  email: string;
}

export interface TutorPage {
  items: Tutor[];
  page: number;
  size: number;
  totalElements: number;
  totalPages: number;
}

export interface TutorRequest {
  firstName: string;
  lastName: string;
  nationalId: string;
  phone: string;
  email: string;
  confirmMatches: boolean;
}

export interface TutorVersionedResponse {
  tutor: Tutor;
  etag: string;
}

export type DogSize = 'PEQUENO' | 'MEDIANO' | 'GRANDE';

export interface Dog {
  id: number;
  name: string;
  breed: string | null;
  size: DogSize;
  birthDate: string | null;
  feedingInstructions: string | null;
  temperament: string | null;
  tutorId: number | null;
  tutorName: string | null;
  tutorNationalId: string | null;
}

export interface DogDetail {
  dog: Dog;
  authorizedPersons: AuthorizedPerson[];
}

export interface DogPage {
  items: Dog[];
  page: number;
  size: number;
  totalElements: number;
  totalPages: number;
}

export interface DogCreateRequest {
  tutorId: number;
  name: string;
  breed: string | null;
  size: DogSize;
  birthDate: string | null;
  feedingInstructions: string | null;
  temperament: string | null;
  confirmMatches: boolean;
}

export interface DogUpdateRequest {
  name: string;
  breed: string | null;
  size: DogSize;
  birthDate: string | null;
  feedingInstructions: string | null;
  temperament: string | null;
  clearBreed: boolean;
  clearBirthDate: boolean;
  clearFeedingInstructions: boolean;
  clearTemperament: boolean;
  confirmMatches: boolean;
}

export interface DogVersionedResponse {
  dog: Dog;
  etag: string;
}

export interface DogDetailVersionedResponse {
  dog: Dog;
  authorizedPersons: AuthorizedPerson[];
  etag: string;
}

export interface CaregiverDogSummary {
  reservationId: number;
  id: number;
  name: string;
  breed: string | null;
  size: DogSize;
  photoAvailable: boolean;
  arrivalAt: string | null;
  stayStatus: string;
  groupName: string | null;
}

export interface CaregiverDogPage {
  items: CaregiverDogSummary[];
  page: number;
  size: number;
  totalElements: number;
  totalPages: number;
}

export interface CaregiverDogDetail {
  reservationId: number;
  id: number;
  name: string;
  breed: string | null;
  size: DogSize;
  birthDate: string | null;
  tutor: { name: string; phone: string } | null;
  photoAvailable: boolean;
  arrivalAt: string | null;
  stayStatus: string;
  modality: ReservationModality;
  groupName: string | null;
  feedingInstructions: string | null;
  temperament: string | null;
  allergies: { description: string }[];
  medications: { id: number; medication: string; dosage: string | null; instructions: string; declaredByTutor: boolean }[];
  incompatibilities: { incompatibleDogName: string; reason: string | null }[];
}

export interface TutorDogSummary {
  id: number;
  name: string;
  breed: string | null;
  size: DogSize;
  photoAvailable: boolean;
}

export interface TutorDogPage {
  items: TutorDogSummary[];
  page: number;
  size: number;
  totalElements: number;
  totalPages: number;
}

export interface TutorMedication {
  medication: string;
  dosage: string | null;
  instructions: string;
  declaredByTutor: boolean;
}

export interface TutorAuthorizedPerson {
  id: number;
  name: string;
  phone: string;
}

export interface TutorProfile {
  id: number;
  firstName: string;
  lastName: string;
  nationalId: string;
  phone: string;
  email: string;
  centerName: string | null;
}

export interface TutorProfileUpdateRequest {
  firstName: string;
  lastName: string;
  phone: string;
}

export interface TutorProfileVersionedResponse {
  profile: TutorProfile;
  etag: string;
}

export interface TutorDogVersionedResponse {
  dog: TutorDogDetail;
  etag: string;
}

export interface TutorDogDetail {
  id: number;
  name: string;
  breed: string | null;
  size: DogSize;
  birthDate: string | null;
  mildIncidentPreference: IncidentNotificationPreference;
  moderateIncidentPreference: IncidentNotificationPreference;
  severeIncidentPreference: IncidentNotificationPreference;
  photoAvailable: boolean;
  feedingInstructions: string | null;
  feedingDeclaredByTutor: boolean;
  allergies: { description: string; declaredByTutor: boolean }[];
  medications: TutorMedication[];
  authorizedPersons: TutorAuthorizedPerson[];
}

export interface TutorDogCreateRequest {
  name: string;
  breed: string | null;
  size: DogSize;
  birthDate: string | null;
  mildIncidentPreference: IncidentNotificationPreference;
  moderateIncidentPreference: IncidentNotificationPreference;
  severeIncidentPreference: IncidentNotificationPreference;
  allergies: { description: string }[];
  medications: { medication: string; dosage: string | null; instructions: string }[];
  authorizedPersons: { name: string; phone: string }[];
}

export interface TutorDogUpdateRequest {
  name: string;
  breed: string | null;
  size: DogSize;
  birthDate: string | null;
  mildIncidentPreference: IncidentNotificationPreference;
  moderateIncidentPreference: IncidentNotificationPreference;
  severeIncidentPreference: IncidentNotificationPreference;
  allergies: { description: string }[];
  medications: { medication: string; dosage: string | null; instructions: string }[];
  authorizedPersons: { id: number | null; name: string; phone: string }[];
  removePhoto: boolean;
}

export interface TutorDailySummary {
  id: number;
  date: string;
  dogName: string;
  status: 'PUBLICADO';
  viewed: boolean;
}

export interface TutorReservation {
  id: number;
  date: string;
  dogName: string;
  status: ReservationStatus;
}

export interface TutorDailySummaryDetail extends TutorDailySummary {
  dogId: number;
  text: string;
  publishedAt: string | null;
}

export interface TutorNotificationCount {
  unreadCount: number;
}

export interface TutorNotification {
  type: TutorNotificationType;
  itemId: number;
  dogId: number;
  dogName: string;
  occurredAt: string;
  read: boolean;
  severity: IncidentSeverity | null;
}

export interface TutorIncidentNoticeDetail {
  id: number;
  dogId: number;
  dogName: string;
  occurredAt: string;
  severity: IncidentSeverity;
  description: string;
  read: boolean;
}
