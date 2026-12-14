import { formatAppDate } from './date-format.pipe';

/**
 * Compatibilidad para llamadas existentes; la presentación se delega al formato compartido.
 */
export function formatSpanishLongDate(
  value: string,
  includeYear: boolean = true,
  capitalizeFirst: boolean = true
): string {
  const format: 'long' | 'long-first' | 'long-no-year' | 'long-first-no-year' =
    capitalizeFirst
      ? includeYear ? 'long-first' : 'long-first-no-year'
      : includeYear ? 'long' : 'long-no-year';
  return formatAppDate(value, format);
}

/**
 * Formatea una fecha ISO con día, mes abreviado y año en español.
 */
export function formatSpanishShortDate(value: string): string {
  return formatAppDate(value, 'short');
}
