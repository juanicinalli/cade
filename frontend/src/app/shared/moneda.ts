import { mensajeAmigable } from '../mensajes-error';
import { Injectable, Pipe, PipeTransform } from '@angular/core';

/**
 * Moneda de visualización (USD / ARS). Los importes se guardan en USD; en ARS se muestran
 * multiplicados por la cotización vigente de la configuración. Solo cambia la vista.
 */
@Injectable({ providedIn: 'root' })
export class MonedaService {
  moneda: 'USD' | 'ARS' = (localStorage.getItem('cade.moneda') as 'USD' | 'ARS') || 'USD';
  cotizacion = 0;

  set(m: 'USD' | 'ARS') {
    this.moneda = m;
    try { localStorage.setItem('cade.moneda', m); } catch { /* sin storage */ }
  }

  formatear(usd: number | null | undefined, decimales?: number): string {
    if (usd === null || usd === undefined) return '—';
    if (this.moneda === 'ARS' && this.cotizacion > 0)
      return '$ ' + numero(usd * this.cotizacion, decimales ?? 0);
    return 'USD ' + numero(usd, decimales ?? 2);
  }
}

export function numero(v: number | null | undefined, decimales = 2): string {
  if (v === null || v === undefined || isNaN(+v)) return '—';
  return (+v).toLocaleString('es-AR', { minimumFractionDigits: decimales, maximumFractionDigits: decimales });
}

/** {{ valorUsd | dinero }} respeta el selector USD / ARS del encabezado. */
@Pipe({ name: 'dinero', standalone: true, pure: false })
export class DineroPipe implements PipeTransform {
  constructor(private m: MonedaService) {}
  transform(usd: number | null | undefined, decimales?: number): string {
    return this.m.formatear(usd, decimales);
  }
}

/** {{ 1234.5 | num:1 }} con formato argentino. */
@Pipe({ name: 'num', standalone: true })
export class NumPipe implements PipeTransform {
  transform(v: number | null | undefined, decimales = 2): string {
    return numero(v, decimales);
  }
}

/** Fecha ISO → dd/mm/aaaa (y hora si se pide). */
@Pipe({ name: 'fecha', standalone: true })
export class FechaPipe implements PipeTransform {
  transform(v: string | null | undefined, conHora = false): string {
    if (!v) return '—';
    const [f, h] = v.split('T');
    const [a, m, d] = f.split('-');
    return `${d}/${m}/${a}` + (conHora && h ? ' ' + h.substring(0, 5) : '');
  }
}

/** Mensaje legible de un error HTTP del backend. */
export function errorDe(e: any): string {
  if (e?.status === 403) return 'No tenés permiso para esta acción.';
  return mensajeAmigable(e);
}
