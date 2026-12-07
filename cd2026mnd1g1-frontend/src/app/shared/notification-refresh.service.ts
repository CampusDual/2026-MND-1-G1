import { Injectable } from '@angular/core';
import { Observable, Subject } from 'rxjs';

export type NotificationAudience = 'TUTOR' | 'CLIENT_DAYCARE';

/**
 * Solicita actualizar el contador de notificaciones desde cualquier vista autenticada.
 */
@Injectable({ providedIn: 'root' })
export class NotificationRefreshService {
  private readonly refreshSubject: Subject<NotificationAudience> = new Subject<NotificationAudience>();
  readonly refreshRequested$: Observable<NotificationAudience> = this.refreshSubject.asObservable();

  requestRefresh(audience: NotificationAudience): void {
    this.refreshSubject.next(audience);
  }
}
