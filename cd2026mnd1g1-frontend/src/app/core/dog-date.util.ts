/**
 * Calcula la edad a partir de una fecha de nacimiento local sin convertirla de zona horaria.
 */
export function calculateDogAge(birthDate: string, today: Date = new Date()): string {
  if (!isValidDateOnly(birthDate)) {
    return 'Fecha no válida';
  }
  const [year, month, day] = birthDate.split('-').map(Number);
  let months: number = (today.getUTCFullYear() - year) * 12 + today.getUTCMonth() + 1 - month;
  if (today.getUTCDate() < day) {
    months -= 1;
  }
  if (months < 0) {
    return 'Edad no disponible';
  }
  const years: number = Math.floor(months / 12);
  if (years > 0) {
    return `${years} ${years === 1 ? 'año' : 'años'}`;
  }
  return months === 0 ? 'Menos de un mes' : `${months} ${months === 1 ? 'mes' : 'meses'}`;
}

/**
 * Formatea una fecha de nacimiento para mostrarla completa en un tooltip.
 */
export function formatDogBirthDate(birthDate: string): string {
  if (!isValidDateOnly(birthDate)) {
    return 'Fecha no disponible';
  }
  const [year, month, day] = birthDate.split('-').map(Number);
  return new Intl.DateTimeFormat('es-ES', {
    weekday: 'long',
    day: 'numeric',
    month: 'long',
    year: 'numeric',
    timeZone: 'UTC'
  }).format(new Date(Date.UTC(year, month - 1, day)));
}

/**
 * Muestra la hora de una fecha ISO local sin segundos ni fracciones.
 */
export function formatLocalTime(dateTime: string | null): string {
  if (dateTime === null) {
    return 'Hora no disponible';
  }
  const time: string | undefined = dateTime.split('T')[1];
  return time !== undefined && /^\d{2}:\d{2}/.test(time)
    ? time.slice(0, 5)
    : 'Hora no disponible';
}

function isValidDateOnly(value: string): boolean {
  if (!/^\d{4}-\d{2}-\d{2}$/.test(value)) {
    return false;
  }
  const [year, month, day] = value.split('-').map(Number);
  const date: Date = new Date(Date.UTC(year, month - 1, day));
  return date.getUTCFullYear() === year
    && date.getUTCMonth() === month - 1
    && date.getUTCDate() === day;
}
