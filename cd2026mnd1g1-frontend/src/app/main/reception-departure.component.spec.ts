import { ComponentFixture, TestBed } from '@angular/core/testing';
import { Title } from '@angular/platform-browser';
import { ActivatedRoute, Router, convertToParamMap } from '@angular/router';
import { of } from 'rxjs';
import { AuthService } from '../core/auth.service';
import { DaycareOperationsService } from '../core/daycare-operations.service';
import { ReceptionDepartureData, ReceptionReservationDetail } from '../core/operational.models';
import { ReceptionDepartureComponent } from './reception-departure.component';

describe('ReceptionDepartureComponent', () => {
  let fixture: ComponentFixture<ReceptionDepartureComponent>;
  let router: jasmine.SpyObj<Router>;
  let daycareService: jasmine.SpyObj<DaycareOperationsService>;

  beforeEach(async () => {
    router = jasmine.createSpyObj<Router>('Router', ['navigate']);
    daycareService = jasmine.createSpyObj<DaycareOperationsService>(
      'DaycareOperationsService',
      ['getReceptionDepartureData', 'getReceptionReservation', 'registerReceptionDeparture']
    );
    daycareService.getReceptionDepartureData.and.returnValue(of(departureData()));
    daycareService.getReceptionReservation.and.returnValue(of(reservationDetail()));
    daycareService.registerReceptionDeparture.and.returnValue(of({
      id: 23,
      reservationId: 12,
      type: 'SALIDA',
      dateTime: '2026-11-19T10:00:00',
      observations: 'Entrega confirmada',
      reservationStatus: 'COMPLETADA',
      collectorType: 'TUTOR',
      collectorName: 'Ana Núñez'
    }));

    await TestBed.configureTestingModule({
      imports: [ReceptionDepartureComponent],
      providers: [
        { provide: AuthService, useValue: { logout: jasmine.createSpy('logout') } },
        { provide: Title, useValue: { setTitle: jasmine.createSpy('setTitle') } },
        { provide: DaycareOperationsService, useValue: daycareService },
        {
          provide: ActivatedRoute,
          useValue: {
            snapshot: {
              queryParamMap: convertToParamMap({ date: '2026-11-19' }),
              paramMap: convertToParamMap({ id: '12' })
            }
          }
        },
        { provide: Router, useValue: router }
      ]
    }).overrideComponent(ReceptionDepartureComponent, { set: { template: '', imports: [] } }).compileComponents();
  });

  it('allows registering a departure without observations', () => {
    spyOn(window, 'confirm').and.returnValue(true);
    fixture = TestBed.createComponent(ReceptionDepartureComponent);
    fixture.detectChanges();

    expect(daycareService.getReceptionReservation).toHaveBeenCalledWith(12);
    expect(TestBed.inject(Title).setTitle).toHaveBeenCalledWith('Registrar salida · Luna');
    fixture.componentInstance.submit();

    expect(daycareService.registerReceptionDeparture).toHaveBeenCalledWith(12, {
      collectorType: 'TUTOR',
      authorizedPersonId: null,
      observations: null
    });
  });

  it('submits only the server-validated collector and optional observations then returns to detail', () => {
    spyOn(window, 'confirm').and.returnValue(true);
    fixture = TestBed.createComponent(ReceptionDepartureComponent);
    fixture.detectChanges();
    fixture.componentInstance.observations = '  Entrega confirmada  ';

    fixture.componentInstance.submit();

    expect(daycareService.registerReceptionDeparture).toHaveBeenCalledWith(12, {
      collectorType: 'TUTOR',
      authorizedPersonId: null,
      observations: 'Entrega confirmada'
    });
    expect(router.navigate).toHaveBeenCalledWith(
      ['/tablero-diario/reservas', 12]
    );
  });
});

function reservationDetail(): ReceptionReservationDetail {
  return {
    id: 12,
    date: '2026-11-19',
    modality: 'DIA_COMPLETO',
    status: 'EN_CURSO',
    groupName: null,
    groupRoom: null,
    caregiverName: null,
    dog: {
      id: 4,
      name: 'Luna',
      breed: null,
      size: 'MEDIANO',
      birthDate: null,
      temperament: null,
      feedingInstructions: null,
      informationDeclaredByTutor: false,
      feedingDeclaredByTutor: false,
      temperamentDeclaredByTutor: false,
      allergies: [],
      medications: []
    },
    tutor: { name: 'Ana Núñez', phone: '981000101' },
    presence: {
      status: 'EN_EL_CENTRO',
      lastEntryAt: '2026-11-19T09:00:00',
      entryPetCondition: null,
      entryObservations: 'Arnés rojo',
      entryResponsible: 'Recepción',
      lastExitAt: null,
      exitResponsible: null,
      collectorType: null,
      collectorName: null,
      exitObservations: null,
      inconsistent: false
    }
  };
}

function departureData(): ReceptionDepartureData {
  return {
    reservationId: 12,
    date: '2026-11-19',
    modality: 'DIA_COMPLETO',
    reservationStatus: 'EN_CURSO',
    dogName: 'Luna',
    tutorId: 4,
    tutorName: 'Ana Núñez',
    entryAt: '2026-11-19T09:00:00',
    entryObservations: 'Arnés rojo',
    presenceStatus: 'EN_EL_CENTRO',
    authorizedPersons: [{ id: 31, name: 'María autorizada' }]
  };
}
