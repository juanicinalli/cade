import { Component } from '@angular/core';
import { CommonModule } from '@angular/common';
import { NavigationEnd, Router, RouterLink, RouterLinkActive, RouterOutlet } from '@angular/router';
import { filter } from 'rxjs';
import { AuthService } from './auth.service';
import { ApiService } from './api.service';
import { MonedaService, numero } from './shared/moneda';

@Component({
  selector: 'app-root',
  standalone: true,
  imports: [CommonModule, RouterOutlet, RouterLink, RouterLinkActive],
  template: `
    <header class="top" *ngIf="auth.usuario$ | async as u">
      <div class="top-in">
        <a routerLink="/inicio" class="logo-link" title="Inicio">
          <img src="assets/logo-cade.svg" alt="CADE Soluciones Innovadoras" class="logo">
        </a>
        <nav aria-label="Principal" *ngIf="!u.debeCambiarClave">
          <a routerLink="/inicio" routerLinkActive="on">Inicio</a>
          <a routerLink="/presupuestos" routerLinkActive="on">Presupuestos</a>
          <a routerLink="/equipos" routerLinkActive="on">Equipamiento</a>
          <a *ngIf="auth.verCostos" routerLink="/materias-primas" routerLinkActive="on">Materias primas</a>
          <a *ngIf="auth.verCostos" routerLink="/proveedores" routerLinkActive="on">Proveedores</a>
          <a routerLink="/clientes" routerLinkActive="on">Clientes</a>
          <a *ngIf="auth.esAdmin" routerLink="/auditoria" routerLinkActive="on">Auditoría</a>
          <a routerLink="/configuracion" routerLinkActive="on">Configuración</a>
          <a *ngIf="auth.esAdmin" routerLink="/usuarios" routerLinkActive="on">Usuarios</a>
        </nav>
        <span class="spacer"></span>
        <div class="seg" role="group" aria-label="Moneda de visualización" *ngIf="!u.debeCambiarClave"
             [title]="'Montos en pesos a $ ' + cotizacionTxt + ' por dólar'">
          <button type="button" [class.on]="moneda.moneda === 'USD'" (click)="moneda.set('USD')">USD</button>
          <button type="button" [class.on]="moneda.moneda === 'ARS'" (click)="moneda.set('ARS')">ARS</button>
        </div>
        <div class="user" [title]="u.email">
          <div class="avatar" [style.background]="colorRol(u.roles)">{{ iniciales(u.nombre) }}</div>
          <div class="user-txt">
            <span class="u-nombre">{{ u.nombre }}</span>
            <span class="u-rol">{{ nombreRol(u.roles) }}</span>
          </div>
          <div class="user-menu">
            <div class="menu-nombre"><strong>{{ u.nombre }}</strong>{{ nombreRol(u.roles) }}</div>
            <a *ngIf="!u.debeCambiarClave" routerLink="/cambiar-clave">Cambiar mi clave</a>
            <a (click)="salir()" class="salir">Salir</a>
          </div>
        </div>
      </div>
    </header>
    <main [class.container]="auth.logueado">
      <router-outlet></router-outlet>
    </main>
  `,
  styles: [`
    .top { background: #fff; border-bottom: 1px solid #E3E6EA; position: sticky; top: 0; z-index: 50; }
    .top-in { max-width: 1440px; margin: 0 auto; padding: 10px 32px; display: flex; align-items: center; gap: 14px; }
    .logo { height: 42px; width: auto; display: block; }
    nav { display: flex; flex-wrap: wrap; min-width: 0; }
    nav a { padding: 9px 8px; border-radius: 6px; text-decoration: none; color: #3F464D; font-weight: 500; font-size: 14px; white-space: nowrap; }
    nav a:hover { background: #F0F3F6; color: #00355E; }
    nav a.on { background: #E8EEF4; color: #00355E; font-weight: 700; }
    .spacer { flex: 1; }
    .user { display: flex; align-items: center; gap: 10px; position: relative; cursor: default; padding: 4px 0; }
    .avatar { width: 38px; height: 38px; border-radius: 50%; color: #fff; display: flex; align-items: center; justify-content: center; font-weight: 700; font-size: 14px; }
    .user-txt { display: flex; flex-direction: column; line-height: 1.25; }
    .u-nombre { font-size: 14px; font-weight: 600; color: #2B3238; }
    .u-rol { font-size: 12px; color: #5B636B; }
    .user-menu { display: none; position: absolute; right: 0; top: 100%; background: #fff; border: 1px solid #E6E9ED; border-radius: 8px;
                 box-shadow: 0 10px 30px rgba(0,0,0,.12); padding: 6px; min-width: 180px; flex-direction: column; }
    .user:hover .user-menu, .user:focus-within .user-menu { display: flex; }
    .user-menu a { padding: 9px 12px; border-radius: 6px; text-decoration: none; font-size: 14px; color: #2B3238; cursor: pointer; }
    .user-menu a:hover { background: #F0F3F6; }
    .user-menu .salir { color: #B82A16; font-weight: 600; }
    .menu-nombre { padding: 8px 12px 10px; border-bottom: 1px solid #EEF0F3; margin-bottom: 4px; font-size: 13px; color: #5B636B; }
    .menu-nombre strong { display: block; color: #2B3238; font-size: 14px; }
    @media (max-width: 1520px) { .user-txt { display: none; } }
    @media (max-width: 900px) { .top-in { padding: 10px 16px; flex-wrap: wrap; } }
  `],
})
export class AppComponent {
  constructor(public auth: AuthService, public moneda: MonedaService, private api: ApiService, private router: Router) {
    // La cotización para mostrar en pesos se toma de la configuración al entrar.
    this.router.events.pipe(filter((e) => e instanceof NavigationEnd)).subscribe(() => {
      if (this.auth.logueado && !this.auth.debeCambiarClave && !this.moneda.cotizacion)
        this.api.configuracion().subscribe({ next: (c) => (this.moneda.cotizacion = +c.cotizacionDolar) });
    });
  }

  get cotizacionTxt(): string {
    return numero(this.moneda.cotizacion, 2);
  }

  iniciales(nombre: string): string {
    return (nombre || '?').split(/\s+/).filter(Boolean).slice(0, 2).map((p) => p[0].toUpperCase()).join('');
  }

  nombreRol(roles: string[]): string {
    if (roles.includes('ADMIN')) return 'Administrador';
    if (roles.includes('COSTOS')) return 'Costos y compras';
    if (roles.includes('COMERCIAL')) return 'Comercial';
    return 'Consulta';
  }

  colorRol(roles: string[]): string {
    if (roles.includes('ADMIN')) return '#3F464D';
    if (roles.includes('COSTOS')) return '#00355E';
    if (roles.includes('COMERCIAL')) return '#B82A16';
    return '#5B636B';
  }

  salir() {
    this.auth.logout();
    this.moneda.cotizacion = 0;
    this.router.navigate(['/login']);
  }
}
