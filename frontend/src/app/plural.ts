import { Pipe, PipeTransform } from '@angular/core';

/**
 * Concordancia de número para textos de la interfaz (reemplaza los "(s)").
 *
 * - n === 1 → `uno`; otro valor → `varios`.
 * - n === 0 → `cero` si se informa (ej.: "sin cambios"), si no `varios`.
 * - Si el texto contiene "%n" se reemplaza por la cantidad; si no, la cantidad
 *   se antepone ("2 equipos nuevos"). Los textos de `uno` y `cero` sin "%n"
 *   no llevan número delante cuando se trata de `cero`.
 */
export function plural(n: number, uno: string, varios: string, cero?: string): string {
  if (n === 0 && cero !== undefined) return cero.replace('%n', '0');
  const texto = n === 1 ? uno : varios;
  return texto.includes('%n') ? texto.replace('%n', String(n)) : `${n} ${texto}`;
}

@Pipe({ name: 'plural', standalone: true })
export class PluralPipe implements PipeTransform {
  transform(n: number | null | undefined, uno: string, varios: string, cero?: string): string {
    return plural(n ?? 0, uno, varios, cero);
  }
}
