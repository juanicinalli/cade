import { HttpErrorResponse } from '@angular/common/http';

export const MSG_SIN_CONEXION = 'No se pudo conectar con el sistema. Probá de nuevo en unos segundos.';
export const MSG_GENERICO = 'Ocurrió un error. Probá de nuevo.';

/** Textos que delatan un mensaje técnico (de Java, de la red o del navegador): nunca se muestran. */
const TECNICO = /exception|validation failed|http failure|unknown error|java\.|org\.|sql|json parse|\bnull\b|\bat [\w$.]+\(|<html/i;

/** Mensaje del servidor si es texto llano y entendible; si no, null. */
function mensajeDelServidor(err: HttpErrorResponse): string | null {
  const m = err.error && typeof err.error === 'object' ? (err.error as { message?: unknown }).message : null;
  if (typeof m !== 'string') return null;
  const t = m.trim();
  return t && t.length <= 400 && !TECNICO.test(t) ? t : null;
}

/**
 * Texto amable para mostrar ante cualquier error de la API.
 *  - Sin respuesta o con la pasarela caída (0, 502, 503, 504): si el sistema mandó su propio
 *    texto claro (ej. "El servicio de lectura de planos no está disponible") se usa ese; si no,
 *    el aviso de conexión.
 *  - Error interno del servidor (500): siempre el texto genérico, nunca el detalle.
 *  - Resto: el texto del sistema si es claro, o el genérico.
 */
export function mensajeAmigable(err: HttpErrorResponse): string {
  const propio = err.status === 500 ? null : mensajeDelServidor(err);
  if ([0, 502, 503, 504].includes(err.status)) return propio ?? MSG_SIN_CONEXION;
  return propio ?? MSG_GENERICO;
}

/**
 * Devuelve el mismo error con textos claros: `message` (lo que muestran las pantallas que no
 * tienen texto propio) siempre amable, y `error.message` (lo que leen casi todas) sólo cuando hay
 * algo claro que decir; si no, queda vacío y la pantalla usa su aviso específico ("No se pudo
 * guardar…"). Conserva `status` y el resto del cuerpo (ej. `motivo`).
 */
export function normalizarError(err: HttpErrorResponse): HttpErrorResponse {
  const texto = mensajeAmigable(err);
  const claro = texto !== MSG_GENERICO ? texto : null;
  let cuerpo = err.error;
  if (!(cuerpo instanceof Blob)) {
    const resto = cuerpo && typeof cuerpo === 'object' ? { ...cuerpo } : {};
    for (const k of ['message', 'error', 'path', 'trace', 'exception', 'timestamp'])
      delete (resto as Record<string, unknown>)[k];
    cuerpo = claro ? { ...resto, message: claro } : resto;
  }
  const nuevo = new HttpErrorResponse({
    error: cuerpo, headers: err.headers, status: err.status, statusText: err.statusText, url: err.url ?? undefined,
  });
  (nuevo as { message: string }).message = texto;
  return nuevo;
}
