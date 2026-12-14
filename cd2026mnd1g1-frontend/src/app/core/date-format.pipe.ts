import { Pipe, PipeTransform } from '@angular/core';

export type DateFormat = 'short' | 'short-current' | 'short-no-year' | 'long' | 'long-first'
  | 'long-no-year' | 'long-first-no-year'
  | 'time' | 'datetime' | 'activity' | 'range';

interface DateParts {
  year: number;
  month: number;
  day: number;
  hour: number | null;
  minute: number | null;
}

/**
 * Formatos visibles compartidos: short para listados, short-current cuando el año actual
 * puede omitirse, long/long-first para texto, time para horas y datetime/activity para eventos.
 * Usa range con un segundo argumento para franjas; los LocalDateTime sin zona son hora local
 * de Europe/Madrid y se muestran sin conversión. No usar para valores enviados al backend.
 */
@Pipe({ name: 'appDate', standalone: true })
export class DateFormatPipe implements PipeTransform {
  private readonly locale: string = 'es-ES';
  private readonly timeZone: string = 'Europe/Madrid';

  transform(
    value: string | number | Date | null | undefined,
    format: DateFormat = 'short',
    endValue?: string | number | Date | null
  ): string {
    if (value === null || value === undefined || value === '') {
      return '';
    }

    if (format === 'time') {
      return this.formatTime(value) ?? 'Hora no disponible';
    }
    if (format === 'range') {
      const start: string | null = this.formatTime(value);
      const end: string | null = endValue ? this.formatTime(endValue) : null;
      return start && end ? `${start}–${end}` : 'Hora no disponible';
    }

    const parts: DateParts | null = typeof value === 'number' ? null : this.getParts(value);
    if (!parts) {
      return format === 'datetime' || format === 'activity'
        ? 'Fecha y hora no disponibles'
        : 'Fecha no disponible';
    }

    if (format === 'datetime' || format === 'activity') {
      if (parts.hour === null || parts.minute === null) {
        return this.formatDate(parts, 'short');
      }
      if (format === 'activity') {
        const relative: string | null = this.relativeDay(parts);
        if (relative) {
          return `${relative} · ${this.formatTimeParts(parts)}`;
        }
      }

      return `${this.formatDate(parts, 'short')} · ${this.formatTimeParts(parts)}`;
    }
    return this.formatDate(parts, format);
  }

  private formatDate(parts: DateParts, format: DateFormat): string {
    const date: Date = new Date(Date.UTC(parts.year, parts.month - 1, parts.day, 12));
    if (format.startsWith('long')) {
      const formatted: string = new Intl.DateTimeFormat(this.locale, {
        weekday: 'long',
        day: 'numeric',
        month: 'long',
        ...(!format.endsWith('no-year') ? { year: 'numeric' as const } : {}),
        timeZone: 'UTC'
      }).format(date);
      return format.startsWith('long-first')
        ? formatted.replace(/^./u, (character: string) => character.toLocaleUpperCase(this.locale))
        : formatted;
    }

    const includeYear: boolean = format === 'short'
      || (format === 'short-current' && parts.year !== this.currentMadridYear());
    return new Intl.DateTimeFormat(this.locale, {
      day: 'numeric',
      month: 'short',
      ...(includeYear ? { year: 'numeric' as const } : {}),
      timeZone: 'UTC'
    }).format(date).replace(/\./gu, '');
  }

  private formatTime(value: string | number | Date): string | null {
    if (typeof value === 'number') {
      return Number.isFinite(value) && value >= 0 && value < 1440
        ? `${this.pad(Math.floor(value / 60))}:${this.pad(value % 60)}`
        : null;
    }
    if (value instanceof Date) {
      return Number.isNaN(value.getTime())
        ? null
        : new Intl.DateTimeFormat(this.locale, {
          hour: '2-digit',
          minute: '2-digit',
          hourCycle: 'h23',
          timeZone: this.timeZone
        }).format(value);
    }

    const timeOnly: RegExpMatchArray | null = value.match(/^(\d{1,2}):([0-5]\d)(?::[0-5]\d(?:\.\d+)?)?$/u);
    if (timeOnly) {
      const hour: number = Number(timeOnly[1]);
      const minute: number = Number(timeOnly[2]);
      return hour < 24 && minute < 60 ? this.pad(hour) + ':' + this.pad(minute) : null;
    }

    const parts: DateParts | null = this.getParts(value);
    return parts?.hour === null || parts?.minute === null || !parts
      ? null
      : this.formatTimeParts(parts);
  }

  private getParts(value: string | Date): DateParts | null {
    if (value instanceof Date) {
      return Number.isNaN(value.getTime()) ? null : this.partsFromInstant(value);
    }

    const dateOnly: RegExpMatchArray | null = value.match(/^(\d{4})-(\d{2})-(\d{2})$/u);
    if (dateOnly) {
      return this.validatedParts(Number(dateOnly[1]), Number(dateOnly[2]), Number(dateOnly[3]), null, null);
    }

    const localDateTime: RegExpMatchArray | null = value.match(
      /^(\d{4})-(\d{2})-(\d{2})[T ](\d{2}):(\d{2})(?::[0-5]\d(?:\.\d+)?)?$/u
    );
    if (localDateTime) {
      return this.validatedParts(
        Number(localDateTime[1]),
        Number(localDateTime[2]),
        Number(localDateTime[3]),
        Number(localDateTime[4]),
        Number(localDateTime[5])
      );
    }

    const instant: Date = new Date(value);
    return Number.isNaN(instant.getTime()) ? null : this.partsFromInstant(instant);
  }

  private validatedParts(
    year: number,
    month: number,
    day: number,
    hour: number | null,
    minute: number | null
  ): DateParts | null {
    const date: Date = new Date(Date.UTC(year, month - 1, day));
    if (date.getUTCFullYear() !== year || date.getUTCMonth() !== month - 1
      || date.getUTCDate() !== day || (hour !== null && (hour > 23 || hour < 0))
      || (minute !== null && (minute > 59 || minute < 0))) {
      return null;
    }
    return { year, month, day, hour, minute };
  }

  private partsFromInstant(value: Date): DateParts {
    const formatted: Intl.DateTimeFormatPart[] = new Intl.DateTimeFormat('en-CA', {
      year: 'numeric',
      month: '2-digit',
      day: '2-digit',
      hour: '2-digit',
      minute: '2-digit',
      hourCycle: 'h23',
      timeZone: this.timeZone
    }).formatToParts(value);
    const part: (type: Intl.DateTimeFormatPartTypes) => number = (type) =>
      Number(formatted.find((item) => item.type === type)?.value);
    return {
      year: part('year'),
      month: part('month'),
      day: part('day'),
      hour: part('hour'),
      minute: part('minute')
    };
  }

  private formatTimeParts(parts: DateParts): string {
    return `${this.pad(parts.hour ?? 0)}:${this.pad(parts.minute ?? 0)}`;
  }

  private relativeDay(parts: DateParts): string | null {
    const today: DateParts = this.partsFromInstant(new Date());
    const targetDay: number = Date.UTC(parts.year, parts.month - 1, parts.day);
    const todayDay: number = Date.UTC(today.year, today.month - 1, today.day);
    const dayDifference: number = Math.round((todayDay - targetDay) / 86_400_000);
    return dayDifference === 0 ? 'Hoy' : dayDifference === 1 ? 'Ayer' : null;
  }

  private currentMadridYear(): number {
    return Number(new Intl.DateTimeFormat('en', {
      year: 'numeric',
      timeZone: this.timeZone
    }).format(new Date()));
  }

  private pad(value: number): string {
    return String(value).padStart(2, '0');
  }
}

const appDateFormatter: DateFormatPipe = new DateFormatPipe();

export function formatAppDate(
  value: string | number | Date | null | undefined,
  format: DateFormat = 'short',
  endValue?: string | number | Date | null
): string {
  return appDateFormatter.transform(value, format, endValue);
}
