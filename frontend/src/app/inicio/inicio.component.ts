import { Component, OnInit } from '@angular/core';
import { CommonModule } from '@angular/common';
import { RouterLink } from '@angular/router';
import { ApiService, Dashboard } from '../api.service';
import { AuthService } from '../auth.service';
import { DineroPipe, FechaPipe, NumPipe, errorDe } from '../shared/moneda';

@Component({
  selector: 'app-inicio',
  standalone: true,
  imports: [CommonModule, RouterLink, DineroPipe, FechaPipe, NumPipe],
  template: `
    <div class="page">
      <div class="title-row">
        <div>
          <span class="eyebrow">{{ hoy }}</span>
          <h1>{{ saludo }}, <b>{{ nombre }}</b></h1>
        </div>
        <div class="acciones">
          <button *ngIf="auth.verCostos" class="sec" routerLink="/importar">Importar lista</button>
          <button *ngIf="auth.tiene('ADMIN','COMERCIAL')" routerLink="/presupuestos/nuevo">Nuevo presupuesto</button>
        </div>
      </div>

      <div *ngIf="error" class="alert err">{{ error }}</div>

      <ng-container *ngIf="d">
        <div class="grid-kpi">
          <div class="kpi">
            <span class="k-lbl">Presupuestos emitidos · {{ mes }}</span>
            <span class="k-val">{{ d.presupuestosMes }}</span>
            <span class="k-sub">{{ d.aceptadosMes }} aceptados</span>
          </div>
          <div class="kpi">
            <span class="k-lbl">Monto cotizado · {{ mes }}</span>
            <span class="k-val">{{ d.montoCotizadoMesUsd | dinero:0 }}</span>
            <span class="k-sub">Cotización $ {{ d.cotizacionDolar | num:2 }} ({{ d.fuenteCotizacion }})</span>
          </div>
          <div class="kpi verde">
            <span class="k-lbl">Presupuestos aceptados</span>
            <span class="k-val">{{ tasa }}%</span>
            <span class="k-sub">de los emitidos este mes</span>
          </div>
          <div class="kpi" [class.alerta]="d.materiasPrimasDesactualizadas > 0" *ngIf="auth.verCostos">
            <span class="k-lbl">Materias primas sin actualizar hace +90 días</span>
            <span class="k-val">{{ d.materiasPrimasDesactualizadas }}</span>
            <a class="link" routerLink="/materias-primas">Ver materias primas</a>
          </div>
        </div>

        <div class="grid-2">
          <div class="card flush">
            <div class="card-head">
              <h2>Últimos <b>presupuestos</b></h2>
              <a class="link" routerLink="/presupuestos">Ver todos</a>
            </div>
            <div class="tabla-wrap">
              <table>
                <thead><tr><th>N°</th><th>Cliente</th><th>Fecha</th><th class="num">Total</th><th>Estado</th></tr></thead>
                <tbody>
                  <tr *ngFor="let p of d.ultimosPresupuestos" class="clic" [routerLink]="['/presupuestos', p.id]">
                    <td class="code">{{ p.numero }}</td>
                    <td>{{ p.cliente }}</td>
                    <td>{{ p.fecha | fecha }}</td>
                    <td class="num">{{ p.total | dinero }}</td>
                    <td><span class="pill {{ p.estado }}">{{ p.estado | titlecase }}</span></td>
                  </tr>
                </tbody>
              </table>
              <div *ngIf="!d.ultimosPresupuestos.length" class="vacio">
                Todavía no hay presupuestos.
                <a *ngIf="auth.tiene('ADMIN','COMERCIAL')" routerLink="/presupuestos/nuevo">Armá el primero</a>
              </div>
            </div>
          </div>

          <div class="card">
            <h2><b>Alertas</b></h2>
            <div *ngFor="let a of d.alertas; let i = index" class="aviso" [class.rojo]="a.includes('cambiaron')"
                 [class.ambar]="a.includes('90 días')">{{ a }}</div>
          </div>
        </div>
      </ng-container>
    </div>
  `,
})
export class InicioComponent implements OnInit {
  d: Dashboard | null = null;
  error = '';

  constructor(private api: ApiService, public auth: AuthService) {}

  ngOnInit() {
    this.api.dashboard().subscribe({ next: (d) => (this.d = d), error: (e) => (this.error = errorDe(e)) });
  }

  get nombre(): string {
    return (this.auth.usuario?.nombre || '').split(' ')[0];
  }

  get saludo(): string {
    const h = new Date().getHours();
    return h < 13 ? 'Buen día' : h < 20 ? 'Buenas tardes' : 'Buenas noches';
  }

  get hoy(): string {
    return new Date().toLocaleDateString('es-AR', { weekday: 'long', day: 'numeric', month: 'long', year: 'numeric' });
  }

  get mes(): string {
    return new Date().toLocaleDateString('es-AR', { month: 'long' });
  }

  get tasa(): number {
    return this.d && this.d.presupuestosMes ? Math.round((this.d.aceptadosMes * 100) / this.d.presupuestosMes) : 0;
  }
}
