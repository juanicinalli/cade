import { Component, OnInit } from '@angular/core';
import { CommonModule } from '@angular/common';
import { FormsModule } from '@angular/forms';
import { Router, RouterLink } from '@angular/router';
import { ApiService, Presupuesto } from '../api.service';
import { AuthService } from '../auth.service';
import { DineroPipe, FechaPipe, errorDe } from '../shared/moneda';

@Component({
  selector: 'app-presupuestos',
  standalone: true,
  imports: [CommonModule, FormsModule, RouterLink, DineroPipe, FechaPipe],
  template: `
    <div class="page">
      <div class="title-row">
        <div><span class="eyebrow">Comercial</span><h1>Historial de <b>presupuestos</b></h1></div>
        <div class="acciones"><button *ngIf="auth.tiene('ADMIN','COMERCIAL')" routerLink="/presupuestos/nuevo">Nuevo presupuesto</button></div>
      </div>
      <div *ngIf="error" class="alert err">{{ error }}</div>

      <div class="card flush">
        <div class="filtros">
          <input type="search" [(ngModel)]="q" placeholder="Buscar por número o cliente">
          <div class="tabs" style="margin:0">
            <button *ngFor="let e of estados" [class.active]="estado === e" (click)="estado = e">{{ e ? (e | titlecase) : 'Todos' }}</button>
          </div>
          <span class="muted">{{ filtrados.length }} presupuestos · {{ totalFiltrado | dinero:0 }}</span>
        </div>
        <div class="tabla-wrap">
          <table>
            <thead><tr><th>N°</th><th>Fecha</th><th>Cliente</th><th>Moneda</th><th class="num">Total</th><th>Estado</th><th>Emitió</th></tr></thead>
            <tbody>
              <tr *ngFor="let p of filtrados" class="clic" (click)="abrir(p)">
                <td class="code">{{ p.numero }}</td>
                <td>{{ p.fecha | fecha }}</td>
                <td>{{ p.cliente }}</td>
                <td>{{ p.moneda }}</td>
                <td class="num"><strong>{{ p.total | dinero }}</strong></td>
                <td><span class="pill {{ p.estado }}">{{ p.estado | titlecase }}</span></td>
                <td class="muted">{{ p.usuario }}</td>
              </tr>
            </tbody>
          </table>
          <div *ngIf="!filtrados.length" class="vacio">No hay presupuestos que coincidan.</div>
        </div>
      </div>
    </div>
  `,
})
export class PresupuestosComponent implements OnInit {
  lista: Presupuesto[] = [];
  q = '';
  estado = '';
  estados = ['', 'BORRADOR', 'ENVIADO', 'ACEPTADO', 'RECHAZADO'];
  error = '';

  constructor(private api: ApiService, public auth: AuthService, private router: Router) {}

  ngOnInit() {
    this.api.presupuestos().subscribe({ next: (p) => (this.lista = p), error: (e) => (this.error = errorDe(e)) });
  }

  get filtrados(): Presupuesto[] {
    const q = this.q.trim().toLowerCase();
    return this.lista.filter((p) => (!this.estado || p.estado === this.estado) &&
      (!q || p.numero.toLowerCase().includes(q) || p.cliente.toLowerCase().includes(q)));
  }

  get totalFiltrado(): number {
    return this.filtrados.reduce((s, p) => s + +p.total, 0);
  }

  abrir(p: Presupuesto) { this.router.navigate(['/presupuestos', p.id]); }
}
