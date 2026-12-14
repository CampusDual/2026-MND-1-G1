import { DateFormatPipe } from './date-format.pipe';

describe('DateFormatPipe', () => {
  let pipe: DateFormatPipe;

  beforeEach(() => {
    pipe = new DateFormatPipe();
  });

  it('formats ISO and local clock values without seconds or fractions', () => {
    expect(pipe.transform('2026-12-14T13:25:22.772983', 'time')).toBe('13:25');
    expect(pipe.transform('13:25:22', 'time')).toBe('13:25');
  });

  it('preserves the wall time of LocalDateTime and converts zoned instants to Madrid', () => {
    expect(pipe.transform('2026-12-14T13:25:22.772983', 'datetime')).toBe('14 dic 2026 · 13:25');
    expect(pipe.transform('2026-12-14T12:25:00Z', 'datetime')).toBe('14 dic 2026 · 13:25');
  });

  it('formats Spanish long dates with optional initial capitalization', () => {
    expect(pipe.transform('2026-12-14', 'long')).toBe('lunes, 14 de diciembre de 2026');
    expect(pipe.transform('2026-12-14', 'long-first')).toBe('Lunes, 14 de diciembre de 2026');
  });

  it('formats ranges and activity dates', () => {
    expect(pipe.transform('13:25', 'range', '14:10')).toBe('13:25–14:10');
    const now: Date = new Date();
    const today: string = new Intl.DateTimeFormat('en-CA', { timeZone: 'Europe/Madrid' }).format(now);
    expect(pipe.transform(`${today}T13:25:22`, 'activity')).toBe('Hoy · 13:25');
  });
});
