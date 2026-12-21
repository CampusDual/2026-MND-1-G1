import { Router } from '@angular/router';
import { ComponentFixture, fakeAsync, TestBed, tick } from '@angular/core/testing';
import { Subject, of } from 'rxjs';
import { AuthService } from '../core/auth.service';
import { DaycareOperationsService } from '../core/daycare-operations.service';
import { ReceptionNavigationStateService } from '../core/reception-navigation-state.service';
import {
  ReceptionPresenceStatus,
  ReceptionReservation,
  ReceptionReservationPage
} from '../core/operational.models';
import { ItWorksComponent } from './it-works.component';


describe('ItWorksComponent', () => {
  let fixture: ComponentFixture<ItWorksComponent>;
  let daycareService: jasmine.SpyObj<DaycareOperationsService>;
  let navigationState: ReceptionNavigationStateService;

  beforeEach(async () => {
    navigationState = new ReceptionNavigationStateService();
    daycareService = jasmine.createSpyObj<DaycareOperationsService>(
      'DaycareOperationsService',
      ['getReceptionReservations']
    );

    await TestBed.configureTestingModule({
      imports: [ItWorksComponent],
      providers: [
        { provide: AuthService, useValue: { logout: jasmine.createSpy('logout') } },
        { provide: DaycareOperationsService, useValue: daycareService },
        { provide: ReceptionNavigationStateService, useValue: navigationState },
        {
          provide: Router,
          useValue: {
            navigate: jasmine.createSpy('navigate').and.resolveTo(true),
            url: '/tablero-diario'
          }
        }
      ]
    }).overrideComponent(ItWorksComponent, { set: { template: '', imports: [] } }).compileComponents();
  });

  it('does not let a previous date response replace the latest selection', () => {
    const oldResponse: Subject<ReceptionReservationPage> = new Subject();
    const currentResponse: Subject<ReceptionReservationPage> = new Subject();
    daycareService.getReceptionReservations.and.returnValues(oldResponse, currentResponse);
    fixture = TestBed.createComponent(ItWorksComponent);
    fixture.detectChanges();

    fixture.componentInstance.selectedDate = '2026-11-17';
    fixture.componentInstance.onDateChanged();
    fixture.componentInstance.selectedDate = '2026-11-18';
    fixture.componentInstance.onDateChanged();
    oldResponse.next(pageWithDog('Fecha antigua'));
    currentResponse.next(pageWithDog('Fecha seleccionada'));

    expect(fixture.componentInstance.reservations[0].dogName).toBe('Fecha seleccionada');
  });

  it('requests the selected date from the backend', () => {
    navigationState.setSelectedDate('2026-11-19');
    daycareService.getReceptionReservations.and.returnValue(of(emptyPage()));
    fixture = TestBed.createComponent(ItWorksComponent);
    fixture.detectChanges();

    expect(daycareService.getReceptionReservations).toHaveBeenCalledWith('2026-11-19', 0, 50);
  });

  it('filters by accent-insensitive partial text and retains the search term', fakeAsync(() => {
    daycareService.getReceptionReservations.and.returnValue(of(emptyPage()));
    fixture = TestBed.createComponent(ItWorksComponent);
    fixture.detectChanges();
    const component: ItWorksComponent = fixture.componentInstance;
    component.reservations = [{
      ...reservation(1, 'SIN_ENTRADA_REGISTRADA'),
      dogName: 'Bella',
      tutorName: 'Ana Núñez',
      groupName: 'Grupo Azul',
      caregiverName: 'Lucía Fernández'
    }];

    component.onSearchChanged('nunez');
    tick(200);

    expect(component.filteredReservations).toHaveSize(1);
    expect(navigationState.getReservationSearchTerm()).toBe('nunez');
  }));

  it('orders reservations by presence while preserving order within each status', () => {
    const items: ReceptionReservation[] = [
      reservation(2, 'EN_EL_CENTRO'),
      reservation(1, 'SIN_ENTRADA_REGISTRADA'),
      reservation(3, 'SALIDA_REGISTRADA'),
      reservation(4, 'REGISTRO_INCOHERENTE'),
      reservation(5, 'EN_EL_CENTRO', 'CANCELADA'),
      reservation(6, 'SIN_ENTRADA_REGISTRADA'),
      reservation(7, 'SIN_ENTRADA_REGISTRADA', 'PENDIENTE')
    ];
    daycareService.getReceptionReservations.and.returnValue(of({
      items,
      page: 0,
      size: 50,
      totalElements: items.length,
      totalPages: 1
    }));
    navigationState.setSelectedDate('2026-11-20');
    fixture = TestBed.createComponent(ItWorksComponent);
    fixture.detectChanges();

    expect(fixture.componentInstance.reservations.map((item) => item.id))
      .toEqual([1, 6, 2, 3, 4, 5, 7]);
  });

  it('uses presence indicators for active reservations and keeps cancellation as reservation status', () => {
    fixture = TestBed.createComponent(ItWorksComponent);
    const component: ItWorksComponent = fixture.componentInstance;

    expect(component.presenceIndicator(reservation(1, 'SIN_ENTRADA_REGISTRADA'))?.cssClass)
      .toBe('presence-pending');
    expect(component.presenceIndicator(reservation(2, 'EN_EL_CENTRO'))?.cssClass)
      .toBe('presence-in-center');
    expect(component.presenceIndicator(reservation(3, 'SALIDA_REGISTRADA'))?.cssClass)
      .toBe('presence-exited');
    expect(component.presenceIndicator(reservation(4, 'EN_EL_CENTRO', 'CANCELADA')))
      .toBeNull();
    expect(component.presenceIndicator(reservation(5, 'SIN_ENTRADA_REGISTRADA', 'PENDIENTE')))
      .toBeNull();
  });

  it('provides the right icon and label for each reservation modality', () => {
    fixture = TestBed.createComponent(ItWorksComponent);
    const component: ItWorksComponent = fixture.componentInstance;

    expect(component.modalityIndicator('DIA_COMPLETO').label).toBe('Día completo');
    expect(component.modalityIndicator('DIA_COMPLETO').icon).toBeTruthy();
    expect(component.modalityIndicator('MANANA').label).toBe('Mañana');
    expect(component.modalityIndicator('MANANA').icon).toBeTruthy();
    expect(component.modalityIndicator('TARDE').label).toBe('Tarde');
    expect(component.modalityIndicator('TARDE').icon).toBeTruthy();
    expect(component.modalityIndicator('MEDIA_JORNADA').icon).toBeNull();
  });

  it('uses the shared dog photo path for reservation avatars', () => {
    fixture = TestBed.createComponent(ItWorksComponent);
    const component: ItWorksComponent = fixture.componentInstance;

    expect(component.dogPhotoUrl(2)).toBe('/images/perros/YorkshireTerrier1.jpg');
  });
});

function pageWithDog(dogName: string): ReceptionReservationPage {
  return {
    items: [{
      id: 1,
      date: '2026-11-18',
      modality: 'DIA_COMPLETO',
      status: 'CONFIRMADA',
      dogId: 2,
      dogName,
      tutorName: 'Ana Núñez',
      presenceStatus: 'SIN_ENTRADA_REGISTRADA',
      groupName: null,
      groupRoom: null,
      caregiverName: null
    }],
    page: 0,
    size: 50,
    totalElements: 1,
    totalPages: 1
  };
}

function emptyPage(): ReceptionReservationPage {
  return { items: [], page: 0, size: 50, totalElements: 0, totalPages: 0 };
}

function reservation(
  id: number,
  presenceStatus: ReceptionPresenceStatus,
  status: ReceptionReservation['status'] = 'CONFIRMADA'
): ReceptionReservation {
  return {
    id,
    date: '2026-11-20',
    modality: 'DIA_COMPLETO',
    status,
    dogId: id,
    dogName: `Perro ${id}`,
    tutorName: 'Ana Núñez',
    presenceStatus,
    groupName: null,
    groupRoom: null,
    caregiverName: null
  };
}

