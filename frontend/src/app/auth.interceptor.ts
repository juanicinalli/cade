import { HttpErrorResponse, HttpInterceptorFn } from '@angular/common/http';
import { inject } from '@angular/core';
import { Router } from '@angular/router';
import { catchError, throwError } from 'rxjs';
import { AuthService } from './auth.service';
import { normalizarError } from './mensajes-error';

/**
 * Agrega la credencial de sesión a las peticiones a /api, desloguea ante un 401 y deja todo error
 * con un texto claro (ver `normalizarError`), para que ninguna pantalla muestre mensajes técnicos.
 */
export const authInterceptor: HttpInterceptorFn = (req, next) => {
  const auth = inject(AuthService);
  const router = inject(Router);
  const token = auth.token;

  const esApiAuth = req.url.includes('/api/auth/login');
  const autorizada =
    token && !esApiAuth
      ? req.clone({ setHeaders: { Authorization: `Bearer ${token}` } })
      : req;

  return next(autorizada).pipe(
    catchError((err) => {
      if (err?.status === 401 && !esApiAuth) {
        auth.logout();
        router.navigate(['/login'], { queryParams: { motivo: 'sesion' } });
      }
      // Clave temporal: el servidor rechaza toda la API menos el cambio de clave.
      if (err?.status === 403 && err?.error?.motivo === 'DEBE_CAMBIAR_CLAVE') {
        auth.marcarClaveTemporal();
        router.navigate(['/cambiar-clave']);
      }
      return throwError(() => (err instanceof HttpErrorResponse ? normalizarError(err) : err));
    })
  );
};
