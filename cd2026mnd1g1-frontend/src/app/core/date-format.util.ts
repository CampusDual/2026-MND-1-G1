/**
 * Formatea una fecha ISO en español y corrige la mayúscula inicial del idioma.
 */
export function formatSpanishLongDate(
  value: string,
  includeYear: boolean = true,
  capitalizeFirst: boolean = true
): string {
  const options: Intl.DateTimeFormatOptions = {
    weekday: 'long',
    day: 'numeric',
    month: 'long',
    timeZone: 'UTC'
  };
  if (includeYear) {
    options.year = 'numeric';
  }
  const formatted: string = new Intl.DateTimeFormat('es-ES', options)
    .format(new Date(`${value}T12:00:00Z`));
  return capitalizeFirst
    ? formatted.replace(/^./u, (character: string) => character.toLocaleUpperCase('es-ES'))
    : formatted;
}

/**
 * Formatea una fecha ISO con día, mes abreviado y año en español.
 */
export function formatSpanishShortDate(value: string): string {
  return new Intl.DateTimeFormat('es-ES', {
    day: 'numeric',
    month: 'short',
    year: 'numeric',
    timeZone: 'UTC'
  }).format(new Date(`${value}T12:00:00Z`));
}
