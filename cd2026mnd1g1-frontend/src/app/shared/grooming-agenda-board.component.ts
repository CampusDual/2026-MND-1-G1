import { CommonModule } from '@angular/common';
import { Component, EventEmitter, Input, OnChanges, Output, SimpleChanges } from '@angular/core';
import { FormsModule } from '@angular/forms';
import { LucideClock, LucideDynamicIcon, LucideIconData } from '@lucide/angular';
import { DateFormatPipe } from '../core/date-format.pipe';
import { formatAppDate } from '../core/date-format.pipe';
import { GROOMING_HOURS } from '../core/grooming-config';
import { GroomerAgenda, GroomerOption, GroomingAppointment } from '../core/operational.models';
import { formatSpanishLongDate } from '../core/date-format.util';

export interface GroomingAgendaSelection {
  groomerId: number;
  time: string;
}

/**
 * Muestra la agenda diaria de peluqueros y permite elegir un hueco libre.
 */
@Component({
  selector: 'app-grooming-agenda-board',
  standalone: true,
  imports: [CommonModule, FormsModule, LucideDynamicIcon, DateFormatPipe],
  templateUrl: './grooming-agenda-board.component.html',
  styleUrl: './grooming-agenda-board.component.scss'
})
export class GroomingAgendaBoardComponent implements OnChanges {
  @Input() groomers: GroomerOption[] = [];
  @Input() agendas: GroomerAgenda[] = [];
  @Input() date: string = '';
  @Input() todayDate: string = '';
  @Input() durationMinutes: number = 0;
  @Input() selectedSlot: GroomingAgendaSelection | null = null;
  @Input() isLoading: boolean = false;
  @Input() errorMessage: string = '';
  @Input() isDisabled: boolean = false;
  @Input() ignoredAppointmentId: number | null = null;
  @Input() limitedGroomerId: number | null = null;
  @Input() preferredTime: string | null = null;
  @Input() preferredGroomerId: number | null = null;
  @Output() readonly dateChange: EventEmitter<string> = new EventEmitter<string>();
  @Output() readonly retryRequested: EventEmitter<void> = new EventEmitter<void>();
  @Output() readonly slotSelected: EventEmitter<GroomingAgendaSelection> =
    new EventEmitter<GroomingAgendaSelection>();

  readonly groomingHours = GROOMING_HOURS;
  readonly clockIcon: LucideIconData = LucideClock.icon;
  readonly openingMinutes: number = this.timeToMinutes(GROOMING_HOURS.start);
  readonly closingMinutes: number = this.timeToMinutes(GROOMING_HOURS.end);
  readonly timelineHeight: number = this.closingMinutes - this.openingMinutes;
  mobileGroomerId: number | null = null;
  private processedPreferredSlot: string = '';

  ngOnChanges(changes: SimpleChanges): void {
    if (changes['groomers'] || changes['limitedGroomerId']) {
      const visibleGroomers: GroomerOption[] = this.visibleGroomers;
      if (!visibleGroomers.some((groomer: GroomerOption) => groomer.id === this.mobileGroomerId)) {
        this.mobileGroomerId = visibleGroomers[0]?.id ?? null;
      }
    }
    if (changes['agendas'] || changes['date'] || changes['preferredTime']
        || changes['preferredGroomerId'] || changes['isLoading']) {
      this.trySelectPreferredSlot();
    }
  }

  get visibleGroomers(): GroomerOption[] {
    return this.limitedGroomerId === null
      ? this.groomers
      : this.groomers.filter((groomer: GroomerOption) => groomer.id === this.limitedGroomerId);
  }

  get timeMarkers(): number[] {
    const markers: number[] = [];
    for (let minute: number = this.openingMinutes; minute <= this.closingMinutes;
         minute += GROOMING_HOURS.stepMinutes) {
      markers.push(minute);
    }
    return markers;
  }

  get selectedDateLabel(): string {
    return this.date ? formatAppDate(this.date, 'long-first') : '';
  }

  changeDay(offset: number): void {
    const selected: Date = new Date(`${this.date}T12:00:00Z`);
    selected.setUTCDate(selected.getUTCDate() + offset);
    const nextDate: string = selected.toISOString().slice(0, 10);
    if (nextDate >= this.todayDate) {
      this.dateChange.emit(nextDate);
    }
  }

  onDateChange(value: string): void {
    if (this.isValidDate(value) && value >= this.todayDate) {
      this.dateChange.emit(value);
    }
  }

  availableSlots(groomerId: number): string[] {
    const agenda: GroomerAgenda | undefined = this.agendas.find(
      (item: GroomerAgenda) => item.groomerId === groomerId && item.date === this.date
    );
    if (agenda === undefined || this.isLoading || !Number.isSafeInteger(this.durationMinutes)
        || this.durationMinutes <= 0) {
      return [];
    }
    const available: string[] = [];
    const now: Date = new Date();
    const currentMinutes: number = now.getHours() * 60 + now.getMinutes();
    for (let minute: number = this.openingMinutes;
         minute + this.durationMinutes <= this.closingMinutes;
         minute += GROOMING_HOURS.stepMinutes) {
      if (this.date === this.todayDate && minute <= currentMinutes) {
        continue;
      }
      if (!this.overlapsAppointment(minute, minute + this.durationMinutes, agenda.appointments)) {
        available.push(this.formatTime(minute));
      }
    }
    return available;
  }

  appointmentsFor(groomerId: number): GroomingAppointment[] {
    const appointments: GroomingAppointment[] = this.agendas.find((agenda: GroomerAgenda) =>
      agenda.groomerId === groomerId && agenda.date === this.date)?.appointments ?? [];
    return appointments.filter((appointment: GroomingAppointment) => {
      if (appointment.status === 'CANCELADA') {
        return false;
      }
      const start: number | null = this.parseTimeMinutes(appointment.time);
      if (start === null || !Number.isSafeInteger(appointment.durationMinutes)
          || appointment.durationMinutes <= 0) {
        return true;
      }
      return start < this.closingMinutes && start + appointment.durationMinutes > this.openingMinutes;
    });
  }

  appointmentTop(appointment: GroomingAppointment): number {
    const start: number | null = this.parseTimeMinutes(appointment.time);
    return start === null ? 0 : Math.max(0, start - this.openingMinutes);
  }

  appointmentHeight(appointment: GroomingAppointment): number {
    const start: number | null = this.parseTimeMinutes(appointment.time);
    if (start === null || !Number.isSafeInteger(appointment.durationMinutes)
        || appointment.durationMinutes <= 0) {
      return GROOMING_HOURS.stepMinutes;
    }
    const clippedStart: number = Math.max(start, this.openingMinutes);
    const clippedEnd: number = Math.min(start + appointment.durationMinutes, this.closingMinutes);
    return Math.max(24, clippedEnd - clippedStart);
  }

  formatSlotRange(time: string): string {
    const start: number = this.timeToMinutes(time);
    return formatAppDate(start, 'range', start + this.durationMinutes);
  }

  slotAriaLabel(groomer: GroomerOption, time: string): string {
    return `${groomer.name}, ${this.selectedDateLabel.toLocaleLowerCase('es-ES')}, de ` +
      `${this.formatTimeForDisplay(time)} a ` +
      `${this.formatTimeForDisplay(this.timeToMinutes(time) + this.durationMinutes)}, libre`;
  }

  isSelectedSlot(groomerId: number, time: string): boolean {
    return this.selectedSlot?.groomerId === groomerId && this.selectedSlot.time === time;
  }

  selectSlot(groomerId: number, time: string): void {
    if (this.isDisabled || !this.availableSlots(groomerId).includes(time)) {
      return;
    }
    this.slotSelected.emit({ groomerId, time });
  }

  timeToMinutes(value: string): number {
    return this.parseTimeMinutes(value) ?? 0;
  }

  formatTimeForDisplay(value: string | number): string {
    const minutes: number = typeof value === 'string' ? this.timeToMinutes(value) : value;
    return formatAppDate(minutes, 'time');
  }

  private trySelectPreferredSlot(): void {
    if (this.preferredTime === null || this.isLoading || !this.date) {
      return;
    }
    const key: string = `${this.date}|${this.preferredGroomerId ?? ''}|${this.preferredTime}`;
    if (key === this.processedPreferredSlot) {
      return;
    }
    const candidates: GroomerOption[] = this.preferredGroomerId === null
      ? this.visibleGroomers
      : this.visibleGroomers.filter((groomer: GroomerOption) => groomer.id === this.preferredGroomerId);
    const preferredTime: string = this.preferredTime;
    const groomer: GroomerOption | undefined = candidates.find(
      (candidate: GroomerOption) => this.availableSlots(candidate.id).includes(preferredTime)
    );
    this.processedPreferredSlot = key;
    if (groomer !== undefined) {
      this.slotSelected.emit({ groomerId: groomer.id, time: preferredTime });
    }
  }

  private overlapsAppointment(start: number, end: number, appointments: GroomingAppointment[]): boolean {
    return appointments.some((appointment: GroomingAppointment) => {
      if (appointment.status === 'CANCELADA' || appointment.id === this.ignoredAppointmentId) {
        return false;
      }
      const existingStart: number | null = this.parseTimeMinutes(appointment.time);
      if (existingStart === null || !Number.isSafeInteger(appointment.durationMinutes)
          || appointment.durationMinutes <= 0) {
        return true;
      }
      const existingEnd: number = existingStart + appointment.durationMinutes;
      return start < existingEnd && end > existingStart;
    });
  }

  private parseTimeMinutes(value: string): number | null {
    const match: RegExpMatchArray | null =
      /^([01]\d|2[0-3]):([0-5]\d)(?::[0-5]\d(?:\.\d+)?)?$/.exec(value);
    return match === null ? null : Number(match[1]) * 60 + Number(match[2]);
  }

  private formatTime(totalMinutes: number): string {
    const hours: string = String(Math.floor(totalMinutes / 60)).padStart(2, '0');
    const minutes: string = String(totalMinutes % 60).padStart(2, '0');
    return `${hours}:${minutes}`;
  }

  private isValidDate(value: string): boolean {
    if (!/^\d{4}-\d{2}-\d{2}$/.test(value)) {
      return false;
    }
    const parsed: Date = new Date(`${value}T00:00:00Z`);
    return !Number.isNaN(parsed.getTime()) && parsed.toISOString().slice(0, 10) === value;
  }
}
