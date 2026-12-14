import { Component, OnInit } from '@angular/core';
import { CommonModule } from '@angular/common';
import { FormsModule } from '@angular/forms';
import { RouterLink } from '@angular/router';
import { ApiService, MateriaPrima, MateriaPrimaRequest, PrecioHist, Proveedor } from '../api.service';
import { DineroPipe, FechaPipe, NumPipe, errorDe } from '../shared/moneda';

@Component({
  selector: 'app-materias-primas',
  standalone: true,
  imports: [CommonModule, FormsModule, RouterLink, DineroPipe, FechaPipe, NumPipe],
  template: `
    <div class="page">
      <div class="title-row">
        <div><span class="eyebrow">Costos</span><h1>Materias <b>primas</b></h1></div>
        <div class="acciones">
          <button class="sec" routerLink="/importar">Importar lista de proveedor</button>
          <button (click)="nueva()">Nueva materia prima</button>
        </div>
      </div>
      <div *ngIf="msg" class="alert ok">{{ msg }}</div>
      <div *ngIf="error && !form" class="alert err">{{ error }}</div>

      <div class="card flush">
        <div class="filtros">
          <input type="search" [(ngModel)]="q" placeholder="Buscar por código, descripción o código del proveedor">
          <select [(ngModel)]="rubro"><option value="">Todos los rubros</option><option *ngFor="let r of rubros" [value]="r">{{ r }}</option></select>
          <select [(ngModel)]="proveedorId"><option [ngValue]="null">Todos los proveedores</option>
            <option *ngFor="let p of proveedores" [ngValue]="p.id">{{ p.razonSocial }}</option></select>
          <label class="chk" style="margin:0"><input type="checkbox" [(ngModel)]="soloViejas"> Sin actualizar +90 días</label>
          <span class="muted">{{ filtradas.length }} de {{ mps.length }}</span>
        </div>
        <div class="tabla-wrap">
          <table>
            <thead><tr>
              <th>Código</th><th>Descripción</th><th>Proveedor</th><th>Cód. proveedor</th><th>Unidad</th>
              <th class="num">Precio lista</th><th class="num">Precio (vista)</th><th class="num">Últ. variación</th>
              <th>Actualizado</th><th class="num">Equipos</th><th></th>
            </tr></thead>
            <tbody>
              <tr *ngFor="let m of filtradas" [class.warn]="vieja(m)">
                <td class="code">{{ m.codigo }}</td>
                <td>{{ m.descripcion }}<div class="muted" *ngIf="m.rubro">{{ m.rubro }}</div></td>
                <td>{{ m.proveedor || '—' }}</td>
                <td class="code">{{ m.codigoProveedor || '—' }}</td>
                <td>{{ m.unidad }}</td>
                <td class="num">{{ m.moneda }} {{ m.precio | num:2 }}</td>
                <td class="num"><strong>{{ m.precioUsd | dinero }}</strong></td>
                <td class="num">
                  <span *ngIf="m.ultimaVariacionPct !== null" [class.up]="m.ultimaVariacionPct > 0" [class.down]="m.ultimaVariacionPct < 0">
                    {{ m.ultimaVariacionPct > 0 ? '+' : '' }}{{ m.ultimaVariacionPct | num:1 }} %</span>
                  <span *ngIf="m.ultimaVariacionPct === null" class="muted">—</span>
                </td>
                <td>{{ m.actualizadoEn | fecha }}</td>
                <td class="num">{{ m.equiposQueLaUsan }}</td>
                <td class="actions">
                  <button class="icon-btn" title="Historial de precios" aria-label="Historial de precios" (click)="verHistorial(m)">
                    <svg width="16" height="16" viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2"><path d="M3 3v5h5"/><path d="M3.05 13A9 9 0 1 0 6 5.3L3 8"/><path d="M12 7v5l4 2"/></svg>
                  </button>
                  <button class="icon-btn edit" title="Editar" aria-label="Editar" (click)="editar(m)">
                    <svg width="16" height="16" viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2"><path d="M12 20h9"/><path d="M16.5 3.5a2.1 2.1 0 0 1 3 3L7 19l-4 1 1-4Z"/></svg>
                  </button>
                </td>
              </tr>
            </tbody>
          </table>
          <div *ngIf="!filtradas.length" class="vacio">No hay materias primas que coincidan.</div>
        </div>
      </div>
    </div>

    <!-- Alta / edición -->
    <div class="modal-overlay" *ngIf="form as f">
      <div class="modal ancho" role="dialog" aria-modal="true">
        <div class="modal-header">
          <h2>{{ editId ? 'Editar' : 'Nueva' }} <b>materia prima</b></h2>
          <button class="modal-close" (click)="form = null" aria-label="Cerrar">×</button>
        </div>
        <div *ngIf="error" class="alert err">{{ error }}</div>
        <div class="form-grid">
          <div><label>Código interno *</label><input type="text" [(ngModel)]="f.codigo" placeholder="MP-0101"></div>
          <div class="span-2"><label>Descripción *</label><input type="text" [(ngModel)]="f.descripcion"></div>
          <div><label>Rubro</label><input type="text" [(ngModel)]="f.rubro" list="rubros"></div>
          <div><label>Unidad *</label>
            <select [(ngModel)]="f.unidad"><option *ngFor="let u of unidades" [value]="u">{{ u }}</option></select></div>
          <div><label>Proveedor</label>
            <select [(ngModel)]="f.proveedorId"><option [ngValue]="null">— Sin proveedor —</option>
              <option *ngFor="let p of proveedores" [ngValue]="p.id">{{ p.razonSocial }}</option></select></div>
          <div><label>Código del proveedor</label><input type="text" [(ngModel)]="f.codigoProveedor">
            <div class="hint">Es el que se cruza con la lista de precios.</div></div>
          <div><label>Precio (sin IVA) *</label><input type="number" min="0" step="0.01" [(ngModel)]="f.precio"></div>
          <div><label>Moneda</label>
            <select [(ngModel)]="f.moneda"><option value="USD">USD</option><option value="ARS">ARS</option></select></div>
          <div><label>IVA (%)</label>
            <select [(ngModel)]="f.ivaPct"><option [ngValue]="21">21</option><option [ngValue]="10.5">10,5</option><option [ngValue]="27">27</option></select></div>
        </div>
        <datalist id="rubros"><option *ngFor="let r of rubros" [value]="r"></option></datalist>
        <label class="chk"><input type="checkbox" [(ngModel)]="f.activo"> Activa</label>
        <div *ngIf="editId && cambiaPrecio" class="aviso ambar" style="margin-top:14px">
          Al guardar el nuevo precio se recalcula el costo de <strong>{{ usos }}</strong> equipo(s) que la usan, y queda en el historial.
        </div>
        <div class="modal-actions">
          <button class="ghost" (click)="form = null">Cancelar</button>
          <button (click)="guardar()" [disabled]="guardando">Guardar</button>
        </div>
      </div>
    </div>

    <!-- Historial -->
    <div class="modal-overlay" *ngIf="historialDe as m">
      <div class="modal" role="dialog" aria-modal="true">
        <div class="modal-header">
          <h2>Historial · <b>{{ m.codigo }}</b></h2>
          <button class="modal-close" (click)="historialDe = null" aria-label="Cerrar">×</button>
        </div>
        <p class="muted">{{ m.descripcion }}</p>
        <table>
          <thead><tr><th>Fecha</th><th class="num">Anterior</th><th class="num">Nuevo</th><th>Origen</th><th>Usuario</th></tr></thead>
          <tbody>
            <tr *ngFor="let h of historial">
              <td>{{ h.fecha | fecha:true }}</td>
              <td class="num">{{ h.precioAnterior === null ? '—' : (h.precioAnterior | num:2) }}</td>
              <td class="num"><strong>{{ h.moneda }} {{ h.precioNuevo | num:2 }}</strong></td>
              <td><span class="pill gris">{{ h.origen }}</span></td>
              <td class="muted">{{ h.usuario }}</td>
            </tr>
          </tbody>
        </table>
      </div>
    </div>
  `,
})
export class MateriasPrimasComponent implements OnInit {
  mps: MateriaPrima[] = [];
  proveedores: Proveedor[] = [];
  q = '';
  rubro = '';
  proveedorId: number | null = null;
  soloViejas = false;
  form: MateriaPrimaRequest | null = null;
  editId: number | null = null;
  precioOriginal = 0;
  usos = 0;
  historialDe: MateriaPrima | null = null;
  historial: PrecioHist[] = [];
  error = '';
  msg = '';
  guardando = false;
  unidades = ['kg', 'm', 'm2', 'u', 'kit', 'tira', 'l'];

  constructor(private api: ApiService) {}

  ngOnInit() {
    this.cargar();
    this.api.proveedores().subscribe({ next: (p) => (this.proveedores = p) });
  }

  cargar() {
    this.api.materiasPrimas().subscribe({ next: (m) => (this.mps = m), error: (e) => (this.error = errorDe(e)) });
  }

  get rubros(): string[] {
    return [...new Set(this.mps.map((m) => m.rubro).filter((r): r is string => !!r))].sort();
  }

  get filtradas(): MateriaPrima[] {
    const q = this.q.trim().toLowerCase();
    return this.mps.filter((m) =>
      (!q || [m.codigo, m.descripcion, m.codigoProveedor].some((v) => (v || '').toLowerCase().includes(q))) &&
      (!this.rubro || m.rubro === this.rubro) &&
      (this.proveedorId === null || m.proveedorId === this.proveedorId) &&
      (!this.soloViejas || this.vieja(m)));
  }

  vieja(m: MateriaPrima): boolean {
    return !!m.actualizadoEn && Date.now() - new Date(m.actualizadoEn).getTime() > 90 * 86400000;
  }

  get cambiaPrecio(): boolean {
    return !!this.form && +this.form.precio !== +this.precioOriginal;
  }

  nueva() {
    this.error = '';
    this.editId = null;
    this.form = { codigo: '', descripcion: '', rubro: null, unidad: 'kg', proveedorId: null, codigoProveedor: null, precio: 0, moneda: 'USD', ivaPct: 21, activo: true };
  }

  editar(m: MateriaPrima) {
    this.error = '';
    this.editId = m.id;
    this.precioOriginal = m.precio;
    this.usos = m.equiposQueLaUsan;
    this.form = {
      codigo: m.codigo, descripcion: m.descripcion, rubro: m.rubro, unidad: m.unidad, proveedorId: m.proveedorId,
      codigoProveedor: m.codigoProveedor, precio: m.precio, moneda: m.moneda, ivaPct: +m.ivaPct, activo: m.activo,
    };
  }

  guardar() {
    if (!this.form) return;
    this.guardando = true;
    this.error = '';
    this.api.guardarMateriaPrima(this.editId, this.form).subscribe({
      next: (m) => {
        this.guardando = false;
        this.msg = this.editId && this.cambiaPrecio
          ? `Precio de ${m.codigo} actualizado. Se recalcularon los equipos que la usan.`
          : `Materia prima ${m.codigo} guardada.`;
        this.form = null;
        this.cargar();
      },
      error: (e) => { this.guardando = false; this.error = errorDe(e); },
    });
  }

  verHistorial(m: MateriaPrima) {
    this.historialDe = m;
    this.historial = [];
    this.api.historialPrecio(m.id).subscribe({ next: (h) => (this.historial = h) });
  }
}
