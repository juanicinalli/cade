import { Component, OnInit } from '@angular/core';
import { CommonModule } from '@angular/common';
import { FormsModule } from '@angular/forms';
import { ApiService, Categoria, Configuracion } from '../api.service';
import { AuthService } from '../auth.service';
import { FechaPipe, NumPipe, errorDe } from '../shared/moneda';

@Component({
  selector: 'app-configuracion',
  standalone: true,
  imports: [CommonModule, FormsModule, FechaPipe, NumPipe],
  template: `
    <div class="page" *ngIf="c">
      <div class="title-row">
        <div><span class="eyebrow">Parámetros del sistema</span><h1><b>Configuración</b></h1></div>
        <div class="acciones" *ngIf="admin"><button (click)="guardar()" [disabled]="guardando">Guardar cambios</button></div>
      </div>
      <div *ngIf="msg" class="alert ok">{{ msg }}</div>
      <div *ngIf="error" class="alert err">{{ error }}</div>
      <p class="muted" style="margin:0" *ngIf="!admin">Solo un administrador puede modificar estos valores.</p>

      <div class="grid-2">
        <div class="page">
          <div class="card">
            <h2>Dólar y <b>costeo</b></h2>
            <div class="form-grid">
              <div><label>Cotización del dólar ($)</label><input type="number" step="0.01" [(ngModel)]="c.cotizacionDolar" [readonly]="!admin"></div>
              <div><label>Fuente</label><input type="text" [(ngModel)]="c.fuenteCotizacion" [readonly]="!admin"></div>
              <div><label>Valor hora de mano de obra (USD)</label><input type="number" step="0.5" [(ngModel)]="c.valorHoraMo" [readonly]="!admin"></div>
              <div><label>Gastos generales por defecto (%)</label><input type="number" step="0.5" [(ngModel)]="c.ggDefectoPct" [readonly]="!admin"></div>
              <div><label>Margen mínimo (%)</label><input type="number" step="0.5" [(ngModel)]="c.margenMinimoPct" [readonly]="!admin">
                <div class="hint">Avisa al editar un equipo por debajo de este margen.</div></div>
            </div>
            <div class="aviso" style="margin-top:14px">Cambiar la cotización o el valor hora recalcula todos los equipos al guardar.
              <span *ngIf="c.actualizadoEn" class="muted"> Última modificación: {{ c.actualizadoEn | fecha:true }}.</span></div>
          </div>

          <div class="card">
            <h2>Presupuestos y <b>PDF</b></h2>
            <div class="form-grid">
              <div><label>IVA de los equipos (%)</label><input type="number" step="0.5" [(ngModel)]="c.ivaPct" [readonly]="!admin"></div>
              <div><label>Punto de venta</label><input type="text" [(ngModel)]="c.puntoVenta" [readonly]="!admin"></div>
              <div><label>Próximo número</label><input type="number" [(ngModel)]="c.proximoNumero" [readonly]="!admin"></div>
              <div><label>Validez por defecto (días)</label><input type="number" [(ngModel)]="c.validezDias" [readonly]="!admin"></div>
              <div class="span-2"><label>Términos y condiciones (pie del PDF)</label>
                <textarea rows="8" [(ngModel)]="c.terminos" [readonly]="!admin"></textarea></div>
            </div>
          </div>
        </div>

        <div class="card flush">
          <div class="card-head"><h2>Márgenes por <b>categoría</b></h2></div>
          <table>
            <thead><tr><th>Categoría</th><th class="num">GG %</th><th class="num">Margen %</th><th></th></tr></thead>
            <tbody>
              <tr *ngFor="let k of categorias">
                <ng-container *ngIf="editCat?.id !== k.id">
                  <td>{{ k.nombre }}</td><td class="num">{{ k.ggPct | num:1 }}</td><td class="num">{{ k.margenPct | num:1 }}</td>
                  <td class="actions"><button *ngIf="admin" class="icon-btn edit" title="Editar" aria-label="Editar" (click)="editarCat(k)">
                    <svg width="16" height="16" viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2"><path d="M12 20h9"/><path d="M16.5 3.5a2.1 2.1 0 0 1 3 3L7 19l-4 1 1-4Z"/></svg></button></td>
                </ng-container>
                <ng-container *ngIf="editCat?.id === k.id && editCat as ec">
                  <td><input type="text" [(ngModel)]="ec.nombre"></td>
                  <td><input type="number" step="0.5" [(ngModel)]="ec.ggPct" style="width:80px"></td>
                  <td><input type="number" step="0.5" [(ngModel)]="ec.margenPct" style="width:80px"></td>
                  <td class="actions"><button class="chico" (click)="guardarCat()">OK</button></td>
                </ng-container>
              </tr>
            </tbody>
          </table>
          <p class="muted" style="padding:0 22px 16px">Cada equipo usa los porcentajes de su categoría salvo que tenga uno propio.
            Cambiar una categoría recalcula sus equipos.</p>
        </div>
      </div>
    </div>
  `,
})
export class ConfiguracionComponent implements OnInit {
  c: Configuracion | null = null;
  categorias: Categoria[] = [];
  editCat: Categoria | null = null;
  error = '';
  msg = '';
  guardando = false;

  constructor(private api: ApiService, private auth: AuthService) {}

  get admin() { return this.auth.esAdmin; }

  ngOnInit() {
    this.api.configuracion().subscribe({ next: (c) => (this.c = c), error: (e) => (this.error = errorDe(e)) });
    this.cargarCategorias();
  }

  cargarCategorias() {
    this.api.categorias().subscribe({ next: (c) => (this.categorias = c) });
  }

  guardar() {
    if (!this.c) return;
    this.guardando = true;
    this.error = '';
    this.api.guardarConfiguracion(this.c).subscribe({
      next: (c) => { this.guardando = false; this.c = c; this.msg = 'Configuración guardada.'; },
      error: (e) => { this.guardando = false; this.error = errorDe(e); },
    });
  }

  editarCat(k: Categoria) { this.editCat = { ...k }; }

  guardarCat() {
    if (!this.editCat) return;
    this.api.guardarCategoria(this.editCat).subscribe({
      next: (k) => { this.editCat = null; this.msg = `Categoría "${k.nombre}" actualizada; sus equipos se recalcularon.`; this.cargarCategorias(); },
      error: (e) => (this.error = errorDe(e)),
    });
  }
}
