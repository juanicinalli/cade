import { Component, OnInit } from '@angular/core';
import { CommonModule } from '@angular/common';
import { FormsModule } from '@angular/forms';
import { Router, RouterLink } from '@angular/router';
import { ApiService, Categoria, Equipo } from '../api.service';
import { AuthService } from '../auth.service';
import { DineroPipe, FechaPipe, NumPipe, errorDe } from '../shared/moneda';

@Component({
  selector: 'app-equipos',
  standalone: true,
  imports: [CommonModule, FormsModule, RouterLink, DineroPipe, FechaPipe, NumPipe],
  template: `
    <div class="page">
      <div class="title-row">
        <div><span class="eyebrow">Catálogo</span><h1><b>Equipamiento</b></h1></div>
        <div class="acciones"><button *ngIf="auth.verCostos" routerLink="/equipos/nuevo">Nuevo equipo</button></div>
      </div>
      <div *ngIf="error" class="alert err">{{ error }}</div>

      <div class="card flush">
        <div class="filtros">
          <input type="search" [(ngModel)]="q" placeholder="Buscar por código o nombre">
          <div class="tabs" style="margin:0">
            <button [class.active]="cat === null" (click)="cat = null">Todas</button>
            <button *ngFor="let c of categorias" [class.active]="cat === c.id" (click)="cat = c.id">{{ c.nombre }}</button>
          </div>
        </div>
        <div class="tabla-wrap">
          <table>
            <thead><tr>
              <th>Código</th><th>Equipo</th><th>Categoría</th>
              <ng-container *ngIf="auth.verCostos"><th class="num">Materiales</th><th class="num">Costo total</th><th class="num">Margen</th></ng-container>
              <th class="num">Precio de venta</th><th>Recalculado</th>
            </tr></thead>
            <tbody>
              <tr *ngFor="let e of filtrados" class="clic" (click)="abrir(e)">
                <td class="code">{{ e.codigo }}</td>
                <td><strong>{{ e.nombre }}</strong> <span *ngIf="e.tieneFoto" class="badge" title="Tiene foto">foto</span></td>
                <td>{{ e.categoria }}</td>
                <ng-container *ngIf="auth.verCostos">
                  <td class="num">{{ e.costoMateriales | dinero }}</td>
                  <td class="num">{{ e.costoTotal | dinero }}</td>
                  <td class="num">{{ e.margenPctEfectivo | num:1 }} %</td>
                </ng-container>
                <td class="num"><strong>{{ e.precioVenta | dinero }}</strong></td>
                <td class="muted">{{ e.recalculadoEn | fecha:true }}</td>
              </tr>
            </tbody>
          </table>
          <div *ngIf="!filtrados.length" class="vacio">No hay equipos que coincidan.</div>
        </div>
      </div>
      <p class="muted" *ngIf="!auth.verCostos">Ves el precio de venta vigente de cada equipo. Los costos y márgenes los ve el área de costos.</p>
    </div>
  `,
})
export class EquiposComponent implements OnInit {
  equipos: Equipo[] = [];
  categorias: Categoria[] = [];
  cat: number | null = null;
  q = '';
  error = '';

  constructor(private api: ApiService, public auth: AuthService, private router: Router) {}

  ngOnInit() {
    this.api.equipos().subscribe({ next: (e) => (this.equipos = e), error: (e) => (this.error = errorDe(e)) });
    this.api.categorias().subscribe({ next: (c) => (this.categorias = c) });
  }

  get filtrados(): Equipo[] {
    const q = this.q.trim().toLowerCase();
    return this.equipos.filter((e) =>
      (this.cat === null || e.categoriaId === this.cat) &&
      (!q || e.codigo.toLowerCase().includes(q) || e.nombre.toLowerCase().includes(q)));
  }

  abrir(e: Equipo) { this.router.navigate(['/equipos', e.id]); }
}
