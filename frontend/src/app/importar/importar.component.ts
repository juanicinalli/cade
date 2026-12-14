import { Component, OnInit } from '@angular/core';
import { CommonModule } from '@angular/common';
import { FormsModule } from '@angular/forms';
import { RouterLink } from '@angular/router';
import { ApiService, ImportacionLista, PreviewImportacion, Proveedor, ResultadoImportacion } from '../api.service';
import { DineroPipe, FechaPipe, NumPipe, errorDe } from '../shared/moneda';

@Component({
  selector: 'app-importar',
  standalone: true,
  imports: [CommonModule, FormsModule, RouterLink, DineroPipe, FechaPipe, NumPipe],
  template: `
    <div class="page">
      <div class="title-row">
        <div><span class="eyebrow">Costos · actualización de precios</span><h1>Importar <b>lista de proveedor</b></h1></div>
      </div>

      <div class="card">
        <h2><b>1.</b> Elegí el proveedor y el archivo</h2>
        <div class="row">
          <div>
            <label>Proveedor</label>
            <select [(ngModel)]="proveedorId" (ngModelChange)="reset()">
              <option [ngValue]="null">— Elegí —</option>
              <option *ngFor="let p of proveedores" [ngValue]="p.id">{{ p.razonSocial }}</option>
            </select>
            <div class="hint" *ngIf="prov as p">Lista en {{ p.monedaLista }}{{ p.preciosConIva ? ' con IVA' : '' }} · código en columna
              <strong>{{ p.colCodigo }}</strong>, precio en <strong>{{ p.colPrecio }}</strong>, desde la fila {{ p.filaInicio }}.
              <a routerLink="/proveedores">Cambiar formato</a></div>
          </div>
          <div>
            <label>Archivo (Excel .xlsx / .xls o CSV)</label>
            <input type="file" accept=".xlsx,.xls,.csv,.txt" (change)="elegirArchivo($event)">
          </div>
        </div>
        <div style="margin-top:16px">
          <button (click)="previsualizar()" [disabled]="!proveedorId || !archivo || cargando">
            {{ cargando ? 'Leyendo…' : 'Ver qué cambia' }}</button>
        </div>
        <div *ngIf="error" class="alert err">{{ error }}</div>
      </div>

      <ng-container *ngIf="preview as pv">
        <div class="card">
          <h2><b>2.</b> Revisá los cambios antes de aplicarlos</h2>
          <div class="grid-kpi">
            <div class="kpi"><span class="k-lbl">Filas leídas</span><span class="k-val">{{ pv.filasLeidas }}</span>
              <span class="k-sub">{{ pv.archivo }}</span></div>
            <div class="kpi"><span class="k-lbl">Coinciden con materias primas</span><span class="k-val">{{ pv.coincidencias }}</span>
              <span class="k-sub">{{ pv.sinCambio }} sin cambio de precio</span></div>
            <div class="kpi alerta"><span class="k-lbl">Suben / bajan</span><span class="k-val">{{ pv.suben }} / {{ pv.bajan }}</span></div>
            <div class="kpi" [class.alerta]="pv.noEncontrados"><span class="k-lbl">Códigos no encontrados</span>
              <span class="k-val">{{ pv.noEncontrados }}</span><span class="k-sub">no se tocan; revisar si son nuevos</span></div>
          </div>

          <div class="tabs" style="margin-top:18px">
            <button [class.active]="tab === 'cambios'" (click)="tab = 'cambios'">Precios ({{ cambiados.length }})</button>
            <button [class.active]="tab === 'equipos'" (click)="tab = 'equipos'">Equipos afectados ({{ pv.equiposAfectados.length }})</button>
            <button [class.active]="tab === 'no'" (click)="tab = 'no'">No encontrados ({{ pv.noEncontrados }})</button>
          </div>

          <div class="tabla-wrap" *ngIf="tab === 'cambios'">
            <table>
              <thead><tr><th>Cód. proveedor</th><th>Materia prima</th><th class="num">Precio actual</th><th class="num">Precio nuevo</th><th class="num">Variación</th></tr></thead>
              <tbody>
                <tr *ngFor="let c of cambiados">
                  <td class="code">{{ c.codigoProveedor }}</td>
                  <td><span class="code">{{ c.codigo }}</span> · {{ c.descripcion }}</td>
                  <td class="num">{{ c.precioAnterior | num:2 }}</td>
                  <td class="num"><strong>{{ c.precioNuevo | num:2 }}</strong></td>
                  <td class="num" [class.up]="c.variacionPct > 0" [class.down]="c.variacionPct < 0">{{ c.variacionPct > 0 ? '+' : '' }}{{ c.variacionPct | num:1 }} %</td>
                </tr>
              </tbody>
            </table>
            <div *ngIf="!cambiados.length" class="vacio">Ningún precio cambia con esta lista.</div>
          </div>

          <div class="tabla-wrap" *ngIf="tab === 'equipos'">
            <table>
              <thead><tr><th>Equipo</th><th>Categoría</th><th class="num">Costo actual</th><th class="num">Costo nuevo</th><th class="num">Variación</th></tr></thead>
              <tbody>
                <tr *ngFor="let e of pv.equiposAfectados">
                  <td><span class="code">{{ e.codigo }}</span> · {{ e.nombre }}</td>
                  <td>{{ e.categoria }}</td>
                  <td class="num">{{ e.costoActual | dinero }}</td>
                  <td class="num"><strong>{{ e.costoNuevo | dinero }}</strong></td>
                  <td class="num" [class.up]="e.variacionPct > 0" [class.down]="e.variacionPct < 0">{{ e.variacionPct > 0 ? '+' : '' }}{{ e.variacionPct | num:1 }} %</td>
                </tr>
              </tbody>
            </table>
            <div *ngIf="!pv.equiposAfectados.length" class="vacio">Ningún equipo cambia de costo.</div>
          </div>

          <div class="tabla-wrap" *ngIf="tab === 'no'">
            <table>
              <thead><tr><th class="num">Fila</th><th>Código</th><th>Descripción</th><th class="num">Precio</th></tr></thead>
              <tbody>
                <tr *ngFor="let n of pv.sinCoincidencia">
                  <td class="num">{{ n.fila }}</td><td class="code">{{ n.codigoProveedor }}</td>
                  <td>{{ n.descripcion || '—' }}</td><td class="num">{{ n.precio | num:2 }}</td>
                </tr>
              </tbody>
            </table>
          </div>

          <div class="modal-actions">
            <button class="ghost" (click)="reset()">Cancelar</button>
            <button (click)="confirmar()" [disabled]="cargando || !cambiados.length">
              Aplicar {{ cambiados.length }} precios y recalcular {{ pv.equiposAfectados.length }} equipos</button>
          </div>
        </div>
      </ng-container>

      <div *ngIf="resultado as r" class="alert ok">
        Listo: se actualizaron <strong>{{ r.actualizadas }}</strong> precios y se recalcularon <strong>{{ r.equiposRecalculados }}</strong> equipos.
        Quedó registrado en el historial y en la auditoría.
      </div>

      <div class="card flush">
        <div class="card-head"><h2>Últimas <b>importaciones</b></h2></div>
        <div class="tabla-wrap">
          <table>
            <thead><tr><th>Fecha</th><th>Proveedor</th><th>Archivo</th><th class="num">Filas</th><th class="num">Suben</th><th class="num">Bajan</th>
              <th class="num">No encontrados</th><th class="num">Equipos recalc.</th><th>Usuario</th></tr></thead>
            <tbody>
              <tr *ngFor="let i of historial">
                <td>{{ i.fecha | fecha:true }}</td><td>{{ nombreProv(i.proveedorId) }}</td><td>{{ i.archivo }}</td>
                <td class="num">{{ i.filasLeidas }}</td><td class="num up">{{ i.suben }}</td><td class="num down">{{ i.bajan }}</td>
                <td class="num">{{ i.noEncontrados }}</td><td class="num">{{ i.equiposRecalculados }}</td><td class="muted">{{ i.usuario }}</td>
              </tr>
            </tbody>
          </table>
          <div *ngIf="!historial.length" class="vacio">Todavía no se importó ninguna lista.</div>
        </div>
      </div>
    </div>
  `,
})
export class ImportarComponent implements OnInit {
  proveedores: Proveedor[] = [];
  proveedorId: number | null = null;
  archivo: File | null = null;
  preview: PreviewImportacion | null = null;
  resultado: ResultadoImportacion | null = null;
  historial: ImportacionLista[] = [];
  tab: 'cambios' | 'equipos' | 'no' = 'cambios';
  cargando = false;
  error = '';

  constructor(private api: ApiService) {}

  ngOnInit() {
    this.api.proveedores().subscribe({ next: (p) => (this.proveedores = p.filter((x) => x.activo)) });
    this.cargarHistorial();
  }

  cargarHistorial() {
    this.api.importaciones().subscribe({ next: (h) => (this.historial = h) });
  }

  get prov(): Proveedor | undefined {
    return this.proveedores.find((p) => p.id === this.proveedorId);
  }

  get cambiados() {
    return (this.preview?.cambios || []).filter((c) => +c.precioAnterior !== +c.precioNuevo);
  }

  nombreProv(id: number): string {
    return this.proveedores.find((p) => p.id === id)?.razonSocial || '#' + id;
  }

  elegirArchivo(ev: Event) {
    const f = (ev.target as HTMLInputElement).files;
    this.archivo = f && f.length ? f[0] : null;
    this.reset();
  }

  reset() {
    this.preview = null;
    this.error = '';
  }

  previsualizar() {
    if (!this.proveedorId || !this.archivo) return;
    this.cargando = true;
    this.error = '';
    this.resultado = null;
    this.api.previewImportacion(this.proveedorId, this.archivo).subscribe({
      next: (p) => { this.cargando = false; this.preview = p; this.tab = 'cambios'; },
      error: (e) => { this.cargando = false; this.error = errorDe(e); },
    });
  }

  confirmar() {
    if (!this.proveedorId || !this.archivo) return;
    this.cargando = true;
    this.api.confirmarImportacion(this.proveedorId, this.archivo).subscribe({
      next: (r) => { this.cargando = false; this.resultado = r; this.preview = null; this.cargarHistorial(); },
      error: (e) => { this.cargando = false; this.error = errorDe(e); },
    });
  }
}
