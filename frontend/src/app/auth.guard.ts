import { inject } from '@angular/core';
import { CanActivateFn, Router } from '@angular/router';
import { AuthService } from './auth.service';

/**
 * Requiere sesión iniciada; si no, redirige al login. Con clave temporal solo se puede estar en
 * la pantalla de cambio de clave: cualquier otra ruta redirige allí hasta que el cambio tenga éxito.
 */
export const authGuard: CanActivateFn = () => {
  const auth = inject(AuthService);
  const router = inject(Router);
  if (!auth.logueado) return router.createUrlTree(['/login']);
  if (auth.debeCambiarClave) return router.createUrlTree(['/cambiar-clave']);
  return true;
};

/** Solo exige sesión iniciada (la usa la pantalla de cambio de clave, que también atiende la clave temporal). */
export const sesionGuard: CanActivateFn = () => {
  const auth = inject(AuthService);
  const router = inject(Router);
  return auth.logueado ? true : router.createUrlTree(['/login']);
};

/** Requiere rol ADMIN; si no, vuelve a la pantalla principal. */
export const adminGuard: CanActivateFn = () => {
  const auth = inject(AuthService);
  const router = inject(Router);
  if (auth.logueado && auth.debeCambiarClave) return router.createUrlTree(['/cambiar-clave']);
  if (auth.esAdmin) return true;
  return router.createUrlTree([auth.logueado ? '/inicio' : '/login']);
};

/** Requiere alguno de los roles indicados en data.roles de la ruta. */
export const rolGuard: CanActivateFn = (route) => {
  const auth = inject(AuthService);
  const router = inject(Router);
  if (!auth.logueado) return router.createUrlTree(['/login']);
  if (auth.debeCambiarClave) return router.createUrlTree(['/cambiar-clave']);
  const roles: string[] = route.data?.['roles'] ?? [];
  return !roles.length || auth.tiene(...roles) ? true : router.createUrlTree(['/inicio']);
};
