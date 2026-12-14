import { Injectable } from '@angular/core';
import { HttpClient } from '@angular/common/http';
import { BehaviorSubject, Observable, tap } from 'rxjs';

const API = '/api';
const STORAGE_KEY = 'cade.auth';

export interface LoginResponse {
  token: string;
  expiraEnMs: number;
  email: string;
  nombre: string;
  roles: string[];
  /** Clave temporal (reseteada por un admin o la del seed): hay que cambiarla antes de seguir. */
  debeCambiarClave?: boolean;
}

export interface SesionUsuario {
  token: string;
  email: string;
  nombre: string;
  roles: string[];
  debeCambiarClave: boolean;
}

@Injectable({ providedIn: 'root' })
export class AuthService {
  private readonly _usuario$ = new BehaviorSubject<SesionUsuario | null>(this.leerStorage());
  readonly usuario$ = this._usuario$.asObservable();

  constructor(private http: HttpClient) {}

  login(email: string, password: string): Observable<LoginResponse> {
    return this.http.post<LoginResponse>(`${API}/auth/login`, { email, password }).pipe(
      tap((r) => this.guardarSesion(r))
    );
  }

  private guardarSesion(r: LoginResponse) {
    const sesion: SesionUsuario = {
      token: r.token,
      email: r.email,
      nombre: r.nombre,
      roles: r.roles || [],
      debeCambiarClave: !!r.debeCambiarClave,
    };
    localStorage.setItem(STORAGE_KEY, JSON.stringify(sesion));
    this._usuario$.next(sesion);
  }

  /** El servidor rechazó una llamada con 403 DEBE_CAMBIAR_CLAVE: la sesión pasa a modo "solo cambiar clave". */
  marcarClaveTemporal() {
    const actual = this._usuario$.value;
    if (!actual || actual.debeCambiarClave) return;
    const sesion = { ...actual, debeCambiarClave: true };
    localStorage.setItem(STORAGE_KEY, JSON.stringify(sesion));
    this._usuario$.next(sesion);
  }

  get debeCambiarClave(): boolean {
    return this._usuario$.value?.debeCambiarClave ?? false;
  }
  /** La recuperación por mail sólo está disponible si el servidor tiene SMTP configurado. */
  configAuth(): Observable<{ recuperoPorMail: boolean }> {
    return this.http.get<{ recuperoPorMail: boolean }>(`${API}/auth/config`);
  }

  recuperar(email: string): Observable<{ mensaje: string }> {
    return this.http.post<{ mensaje: string }>(`${API}/auth/recuperar`, { email });
  }

  restablecer(token: string, password: string): Observable<{ mensaje: string }> {
    return this.http.post<{ mensaje: string }>(`${API}/auth/restablecer`, { token, password });
  }

  /**
   * Cambia la clave propia. El servidor cierra todas las sesiones anteriores (incluida esta) y
   * devuelve un token nuevo: se reemplaza en el storage para que el usuario siga adentro.
   */
  cambiarClave(actual: string, nueva: string): Observable<LoginResponse> {
    return this.http.put<LoginResponse>(`${API}/auth/clave`, { actual, nueva }).pipe(
      tap((r) => this.guardarSesion(r))
    );
  }

  logout() {
    localStorage.removeItem(STORAGE_KEY);
    this._usuario$.next(null);
  }

  get usuario(): SesionUsuario | null {
    return this._usuario$.value;
  }

  get token(): string | null {
    return this._usuario$.value?.token ?? null;
  }

  get logueado(): boolean {
    return !!this._usuario$.value;
  }

  get esAdmin(): boolean {
    return this._usuario$.value?.roles.includes('ADMIN') ?? false;
  }

  /** Tiene alguno de esos roles (ADMIN, COSTOS, COMERCIAL, CONSULTA). */
  tiene(...roles: string[]): boolean {
    const r = this._usuario$.value?.roles ?? [];
    return roles.some((x) => r.includes(x));
  }

  /** Costos, márgenes y materias primas: solo ADMIN y COSTOS. */
  get verCostos(): boolean {
    return this.tiene('ADMIN', 'COSTOS');
  }

  private leerStorage(): SesionUsuario | null {
    try {
      const raw = localStorage.getItem(STORAGE_KEY);
      return raw ? (JSON.parse(raw) as SesionUsuario) : null;
    } catch {
      return null;
    }
  }
}
