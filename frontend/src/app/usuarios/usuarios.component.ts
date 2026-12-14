import { PluralPipe } from '../plural';
import { Component, OnInit } from '@angular/core';
import { CommonModule } from '@angular/common';
import { FormsModule } from '@angular/forms';
import { ApiService, Usuario, Rol, NuevoUsuario } from '../api.service';
import { AuthService } from '../auth.service';
import { CLAVE_MIN, validarClaveNueva } from '../clave-reglas';

@Component({
  selector: 'app-usuarios',
  standalone: true,
  imports: [CommonModule, FormsModule, PluralPipe],
  template: `
    <div class="card">
      <h1>Usuarios y roles</h1>
      <p class="muted">Gestioná quién puede acceder al sistema y con qué permisos.
        <strong>ADMIN</strong> tiene acceso total; <strong>COSTOS</strong> carga materias primas, listas y costos de equipos; <strong>COMERCIAL</strong> gestiona clientes y presupuestos (ve precios de venta, no costos); <strong>CONSULTA</strong> solo mira.</p>
      <div *ngIf="msg" class="alert ok">{{ msg }}</div>
      <div *ngIf="error" class="alert err">{{ error }}</div>
    </div>

    <div class="card">
      <h2>Nuevo usuario</h2>
      <div class="row">
        <div><label>Email</label><input type="email" [(ngModel)]="form.email" placeholder="usuario@cade.ar"></div>
        <div><label>Nombre</label><input type="text" [(ngModel)]="form.nombre"></div>
        <div><label>Clave</label><input type="password" [(ngModel)]="form.password" placeholder="mínimo 10 caracteres"></div>
      </div>
      <label style="margin-top:12px">Roles</label>
      <div class="roles-pick">
        <label *ngFor="let r of roles" class="chk">
          <input type="checkbox" [checked]="form.roles.includes(r.nombre)" (change)="toggleRolNuevo(r.nombre)">
          {{ r.nombre }}
        </label>
      </div>
      <div style="margin-top:14px">
        <button (click)="crear()" [disabled]="creando">{{ creando ? 'Creando…' : 'Crear usuario' }}</button>
      </div>
    </div>

    <div class="card">
      <h2>{{ usuarios.length | plural:'usuario':'usuarios':'Sin usuarios' }}</h2>
      <table>
        <thead><tr>
          <th>Email</th><th>Nombre</th><th>Roles</th><th class="center">Estado</th><th></th>
        </tr></thead>
        <tbody>
          <tr *ngFor="let u of usuarios" [class.warn]="!u.activo">
            <td>{{ u.email }}</td>
            <td>{{ u.nombre }}</td>
            <td>
              <ng-container *ngIf="editandoRolesId !== u.id">
                <span *ngFor="let rn of u.roles" class="badge">{{ rn }}</span>
                <span *ngIf="!u.roles.length" class="muted">— sin roles</span>
              </ng-container>
              <div *ngIf="editandoRolesId === u.id" class="roles-pick">
                <label *ngFor="let r of roles" class="chk">
                  <input type="checkbox" [checked]="rolesEdit.includes(r.nombre)" (change)="toggleRolEdit(r.nombre)">
                  {{ r.nombre }}
                </label>
                <div style="margin-top:8px; display:flex; gap:8px">
                  <button (click)="guardarRoles(u)">Guardar</button>
                  <button class="sec" (click)="cancelarRoles()">Cancelar</button>
                </div>
              </div>
            </td>
            <td class="center">
              <span [style.color]="u.activo ? '#0f5132' : '#842029'">{{ u.activo ? 'Activo' : 'Inactivo' }}</span>
            </td>
            <td class="center actions" style="white-space:nowrap">
              <button class="icon-btn edit" title="Editar roles" aria-label="Editar roles"
                      (click)="editarRoles(u)" [disabled]="editandoRolesId === u.id">
                <svg viewBox="0 0 24 24" width="17" height="17" fill="none" stroke="currentColor"
                     stroke-width="2" stroke-linecap="round" stroke-linejoin="round">
                  <path d="M12 20h9"></path>
                  <path d="M16.5 3.5a2.121 2.121 0 0 1 3 3L7 19l-4 1 1-4 12.5-12.5z"></path>
                </svg>
              </button>
              <button class="icon-btn" title="Restablecer clave" aria-label="Restablecer clave"
                      (click)="abrirReseteo(u)" [disabled]="esYo(u)">
                <svg viewBox="0 0 24 24" width="17" height="17" fill="none" stroke="currentColor"
                     stroke-width="2" stroke-linecap="round" stroke-linejoin="round">
                  <rect x="3" y="11" width="18" height="11" rx="2" ry="2"></rect>
                  <path d="M7 11V7a5 5 0 0 1 10 0v4"></path>
                </svg>
              </button>
              <button class="icon-btn" [title]="u.activo ? 'Desactivar' : 'Activar'"
                      [attr.aria-label]="u.activo ? 'Desactivar' : 'Activar'"
                      (click)="alternarEstado(u)" [disabled]="esYo(u)">
                <svg *ngIf="u.activo" viewBox="0 0 24 24" width="17" height="17" fill="none" stroke="currentColor"
                     stroke-width="2" stroke-linecap="round" stroke-linejoin="round">
                  <path d="M18.36 6.64a9 9 0 1 1-12.73 0"></path><line x1="12" y1="2" x2="12" y2="12"></line>
                </svg>
                <svg *ngIf="!u.activo" viewBox="0 0 24 24" width="17" height="17" fill="none" stroke="currentColor"
                     stroke-width="2" stroke-linecap="round" stroke-linejoin="round">
                  <path d="M22 11.08V12a10 10 0 1 1-5.93-9.14"></path><polyline points="22 4 12 14.01 9 11.01"></polyline>
                </svg>
              </button>
              <button class="icon-btn del" title="Eliminar" aria-label="Eliminar"
                      (click)="eliminar(u)" [disabled]="esYo(u)">
                <svg viewBox="0 0 24 24" width="17" height="17" fill="none" stroke="currentColor"
                     stroke-width="2" stroke-linecap="round" stroke-linejoin="round">
                  <path d="M3 6h18"></path>
                  <path d="M8 6V4a2 2 0 0 1 2-2h4a2 2 0 0 1 2 2v2"></path>
                  <path d="M19 6l-1 14a2 2 0 0 1-2 2H8a2 2 0 0 1-2-2L5 6"></path>
                </svg>
              </button>
            </td>
          </tr>
        </tbody>
      </table>
    </div>

    <div class="card" *ngIf="reseteando as ru">
      <h2>Restablecer clave de {{ ru.email }}</h2>
      <p class="muted">Definí una clave nueva y pasásela al usuario por un canal seguro. Se cierran sus sesiones abiertas.
        Para cambiar tu propia clave usá "Cambiar mi clave" en el menú.</p>
      <div class="row">
        <div><label>Clave nueva</label>
          <input type="password" [(ngModel)]="claveReseteo" autocomplete="new-password"
                 [placeholder]="'mínimo ' + claveMin + ' caracteres'"></div>
        <div><label>Repetir clave</label>
          <input type="password" [(ngModel)]="claveReseteoConfirm" autocomplete="new-password"></div>
      </div>
      <div style="margin-top:14px; display:flex; gap:8px">
        <button (click)="confirmarReseteo(ru)" [disabled]="guardandoClave">{{ guardandoClave ? 'Guardando…' : 'Restablecer clave' }}</button>
        <button class="sec" (click)="cancelarReseteo()">Cancelar</button>
      </div>
    </div>
  `,
  styles: [`
    .roles-pick { display: flex; flex-wrap: wrap; gap: 14px; }
    .chk { display: inline-flex; align-items: center; gap: 6px; font-weight: 500; margin: 0; cursor: pointer; }
    .chk input { width: auto; }
  `],
})
export class UsuariosComponent implements OnInit {
  usuarios: Usuario[] = [];
  roles: Rol[] = [];
  form: NuevoUsuario = this.vacio();
  creando = false;
  msg = '';
  error = '';

  readonly claveMin = CLAVE_MIN;
  reseteando: Usuario | null = null;
  claveReseteo = '';
  claveReseteoConfirm = '';
  guardandoClave = false;

  editandoRolesId: number | null = null;
  rolesEdit: string[] = [];

  constructor(private api: ApiService, private auth: AuthService) {}

  ngOnInit() {
    this.cargar();
    this.api.listarRoles().subscribe({ next: (r) => (this.roles = r) });
  }

  vacio(): NuevoUsuario {
    return { email: '', nombre: '', password: '', roles: ['CONSULTA'] };
  }

  cargar() {
    this.api.listarUsuarios().subscribe({
      next: (r) => (this.usuarios = r),
      error: (e) => (this.error = e?.error?.message || 'Error al cargar usuarios'),
    });
  }

  esYo(u: Usuario): boolean {
    return this.auth.usuario?.email === u.email;
  }

  toggleRolNuevo(nombre: string) {
    this.form.roles = this.form.roles.includes(nombre)
      ? this.form.roles.filter((r) => r !== nombre)
      : [...this.form.roles, nombre];
  }

  crear() {
    this.error = ''; this.msg = '';
    if (!this.form.email || !this.form.nombre || !this.form.password) {
      this.error = 'Completá email, nombre y clave.';
      return;
    }
    const problema = validarClaveNueva(this.form.password);
    if (problema) {
      this.error = problema;
      return;
    }
    this.creando = true;
    this.api.crearUsuario(this.form).subscribe({
      next: () => {
        this.creando = false;
        this.msg = 'Usuario creado. Deberá cambiar la clave en su primer ingreso.';
        this.form = this.vacio();
        this.cargar();
      },
      error: (e) => {
        this.creando = false;
        this.error = e?.error?.message || 'No se pudo crear el usuario';
      },
    });
  }

  editarRoles(u: Usuario) {
    this.editandoRolesId = u.id;
    this.rolesEdit = [...u.roles];
  }

  cancelarRoles() {
    this.editandoRolesId = null;
    this.rolesEdit = [];
  }

  toggleRolEdit(nombre: string) {
    this.rolesEdit = this.rolesEdit.includes(nombre)
      ? this.rolesEdit.filter((r) => r !== nombre)
      : [...this.rolesEdit, nombre];
  }

  guardarRoles(u: Usuario) {
    this.error = ''; this.msg = '';
    this.api.actualizarRolesUsuario(u.id, this.rolesEdit).subscribe({
      next: () => { this.msg = `Roles de ${u.email} actualizados.`; this.cancelarRoles(); this.cargar(); },
      error: (e) => (this.error = e?.error?.message || 'No se pudieron actualizar los roles'),
    });
  }

  alternarEstado(u: Usuario) {
    this.error = ''; this.msg = '';
    this.api.cambiarEstadoUsuario(u.id, !u.activo).subscribe({
      next: () => { this.msg = `Usuario ${!u.activo ? 'activado' : 'desactivado'}.`; this.cargar(); },
      error: (e) => (this.error = e?.error?.message || 'No se pudo cambiar el estado'),
    });
  }

  abrirReseteo(u: Usuario) {
    this.error = ''; this.msg = '';
    this.reseteando = u;
    this.claveReseteo = '';
    this.claveReseteoConfirm = '';
  }

  cancelarReseteo() {
    this.reseteando = null;
    this.claveReseteo = '';
    this.claveReseteoConfirm = '';
  }

  confirmarReseteo(u: Usuario) {
    this.error = ''; this.msg = '';
    const problema = validarClaveNueva(this.claveReseteo, this.claveReseteoConfirm);
    if (problema) {
      this.error = problema;
      return;
    }
    this.guardandoClave = true;
    this.api.restablecerClaveUsuario(u.id, this.claveReseteo).subscribe({
      next: () => {
        this.guardandoClave = false;
        this.msg = `Clave de ${u.email} restablecida. Sus sesiones abiertas se cerraron.`;
        this.cancelarReseteo();
      },
      error: (e) => {
        this.guardandoClave = false;
        this.error = e?.error?.message || 'No se pudo restablecer la clave';
      },
    });
  }

  eliminar(u: Usuario) {
    if (!confirm(`¿Eliminar al usuario ${u.email}?`)) return;
    this.error = ''; this.msg = '';
    this.api.eliminarUsuario(u.id).subscribe({
      next: () => { this.msg = 'Usuario eliminado.'; this.cargar(); },
      error: (e) => (this.error = e?.error?.message || 'No se pudo eliminar'),
    });
  }
}
