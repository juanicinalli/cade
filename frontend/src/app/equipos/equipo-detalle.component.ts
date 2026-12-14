import { Component, OnDestroy, OnInit } from '@angular/core';
import { CommonModule } from '@angular/common';
import { FormsModule } from '@angular/forms';
import { ActivatedRoute, Router, RouterLink } from '@angular/router';
import { ApiService, Categoria, Configuracion, CostoHist, Equipo, EquipoRequest, MateriaPrima } from '../api.service';
import { AuthService } from '../auth.service';
import { DineroPipe, FechaPipe, NumPipe, errorDe } from '../shared/moneda';

interface FilaComp { materiaPrimaId: number | null; cantidad: number; }

@Component({
  selector: 'app-equipo-detalle',
  standalone: true,
  imports: [CommonModule, FormsModule, RouterLink, DineroPipe, FechaPipe, NumPipe],
  template: `
    <div class="page">
      <div class="title-row">
        <div>
          <span class="eyebrow"><a routerLink="/equipos">Equipamiento</a> · {{ e?.categoria || 'Nuevo' }}</span>
          <h1 *ngIf="!editando && e">{{ e.nombre }} <b>{{ e.codigo }}</b></h1>
          <h1 *ngIf="editando">{{ id ? 'Editar' : 'Nuevo' }} <b>equipo</b></h1>
        </div>
        <div class="acciones" *ngIf="!editando && e && auth.verCostos">
          <button class="ghost" (click)="duplicar()">Duplicar</button>
          <button (click)="editar()">Editar</button>
        </div>
      </div>
      <div *ngIf="msg" class="alert ok">{{ msg }}</div>
      <div *ngIf="error" class="alert err">{{ error }}</div>

      <!-- ===================== VISTA ===================== -->
      <ng-container *ngIf="!editando && e">
        <div class="grid-2">
          <div class="card">
            <div style="display:flex; gap:20px; flex-wrap:wrap">
              <div class="foto">
                <img *ngIf="fotoUrl" [src]="fotoUrl" alt="Foto de {{ e.nombre }}">
                <span *ngIf="!fotoUrl" class="muted">Sin foto</span>
              </div>
              <div style="flex:1; min-width:240px">
                <p style="margin-top:0">{{ e.descripcion || 'Sin descripción.' }}</p>
                <p class="muted">Precio de venta vigente</p>
                <div style="font-size:30px; font-weight:800; color:var(--navy)">{{ e.precioVenta | dinero }}</div>
                <p class="muted">sin IVA · recalculado {{ e.recalculadoEn | fecha:true }}</p>
                <label *ngIf="auth.verCostos" class="sec-file">
                  <input type="file" accept="image/*" (change)="subirFoto($event)"> Cambiar foto
                </label>
              </div>
            </div>
          </div>

          <div class="card" *ngIf="auth.verCostos">
            <h2>Formación del <b>precio</b></h2>
            <table class="desglose">
              <tr><td>Materiales</td><td class="num">{{ e.costoMateriales | dinero }}</td></tr>
              <tr><td>Mano de obra ({{ e.horasMo | num:1 }} h)</td><td class="num">{{ e.manoObra | dinero }}</td></tr>
              <tr><td>Otros costos</td><td class="num">{{ e.otrosCostos | dinero }}</td></tr>
              <tr><td>Gastos generales ({{ e.ggPctEfectivo | num:1 }} %)</td><td class="num">{{ e.gg | dinero }}</td></tr>
              <tr class="total"><td>Costo total</td><td class="num">{{ e.costoTotal | dinero }}</td></tr>
              <tr><td>Margen ({{ e.margenPctEfectivo | num:1 }} %{{ e.margenPct === null ? ', de la categoría' : '' }})</td>
                  <td class="num">{{ (e.precioVenta - (e.costoTotal || 0)) | dinero }}</td></tr>
              <tr class="total"><td>Precio de venta</td><td class="num">{{ e.precioVenta | dinero }}</td></tr>
            </table>
          </div>
        </div>

        <div class="card flush" *ngIf="auth.verCostos">
          <div class="card-head"><h2>Detalle de <b>materiales</b></h2><span class="muted">{{ e.componentes.length }} ítems</span></div>
          <div class="tabla-wrap">
            <table>
              <thead><tr><th>Código</th><th>Materia prima</th><th>Proveedor</th><th class="num">Cantidad</th><th>Unidad</th>
                <th class="num">Precio unit.</th><th class="num">Subtotal</th><th>Precio al</th></tr></thead>
              <tbody>
                <tr *ngFor="let c of e.componentes">
                  <td class="code">{{ c.codigo }}</td><td>{{ c.descripcion }}</td><td class="muted">{{ c.proveedor || '—' }}</td>
                  <td class="num">{{ c.cantidad | num:2 }}</td><td>{{ c.unidad }}</td>
                  <td class="num">{{ c.precioUnitUsd | dinero }}</td><td class="num"><strong>{{ c.subtotalUsd | dinero }}</strong></td>
                  <td class="muted">{{ c.precioActualizadoEn | fecha }}</td>
                </tr>
                <tr class="total"><td colspan="6">Total materiales</td><td class="num">{{ e.costoMateriales | dinero }}</td><td></td></tr>
              </tbody>
            </table>
          </div>
        </div>

        <div class="card flush" *ngIf="auth.verCostos && historial.length">
          <div class="card-head"><h2>Historial de <b>costo</b></h2></div>
          <table>
            <thead><tr><th>Fecha</th><th class="num">Costo anterior</th><th class="num">Costo nuevo</th><th class="num">Variación</th><th>Motivo</th></tr></thead>
            <tbody>
              <tr *ngFor="let h of historial">
                <td>{{ h.fecha | fecha:true }}</td>
                <td class="num">{{ h.costoAnterior | dinero }}</td>
                <td class="num"><strong>{{ h.costoNuevo | dinero }}</strong></td>
                <td class="num" [class.up]="variacion(h) > 0" [class.down]="variacion(h) < 0">{{ h.costoAnterior ? ((variacion(h) > 0 ? '+' : '') + (variacion(h) | num:1) + ' %') : '—' }}</td>
                <td>{{ h.motivo }}</td>
              </tr>
            </tbody>
          </table>
        </div>
      </ng-container>

      <!-- ===================== EDICIÓN ===================== -->
      <ng-container *ngIf="editando && f">
        <div class="grid-2">
          <div class="card">
            <h2>Datos del <b>equipo</b></h2>
            <div class="form-grid">
              <div><label>Código *</label><input type="text" [(ngModel)]="f.codigo" placeholder="EQ-PP-012"></div>
              <div><label>Categoría *</label>
                <select [(ngModel)]="f.categoriaId"><option *ngFor="let c of categorias" [ngValue]="c.id">{{ c.nombre }}</option></select></div>
              <div class="span-2"><label>Nombre *</label><input type="text" [(ngModel)]="f.nombre"></div>
              <div class="span-2"><label>Descripción (sale en el PDF)</label><textarea rows="3" [(ngModel)]="f.descripcion"></textarea></div>
              <div><label>Horas de mano de obra</label><input type="number" min="0" step="0.5" [(ngModel)]="f.horasMo"></div>
              <div><label>Otros costos (USD)</label><input type="number" min="0" step="1" [(ngModel)]="f.otrosCostos"></div>
              <div><label>Gastos generales (%)</label><input type="number" min="0" step="0.5" [(ngModel)]="f.ggPct" [placeholder]="'De la categoría: ' + (cat?.ggPct ?? '')">
                <div class="hint">Vacío = usa el de la categoría</div></div>
              <div><label>Margen (%)</label><input type="number" min="0" step="0.5" [(ngModel)]="f.margenPct" [placeholder]="'De la categoría: ' + (cat?.margenPct ?? '')">
                <div class="hint">Vacío = usa el de la categoría</div></div>
            </div>
            <label class="chk"><input type="checkbox" [(ngModel)]="f.activo"> Activo</label>
          </div>
          <div class="card">
            <h2>Precio <b>en vivo</b></h2>
            <table class="desglose">
              <tr><td>Materiales</td><td class="num">{{ calc.materiales | dinero }}</td></tr>
              <tr><td>Mano de obra</td><td class="num">{{ calc.mo | dinero }}</td></tr>
              <tr><td>Otros</td><td class="num">{{ calc.otros | dinero }}</td></tr>
              <tr><td>Gastos generales ({{ calc.ggPct | num:1 }} %)</td><td class="num">{{ calc.gg | dinero }}</td></tr>
              <tr class="total"><td>Costo total</td><td class="num">{{ calc.total | dinero }}</td></tr>
              <tr><td>Margen ({{ calc.margenPct | num:1 }} %)</td><td class="num">{{ calc.venta - calc.total | dinero }}</td></tr>
              <tr class="total"><td>Precio de venta</td><td class="num">{{ calc.venta | dinero }}</td></tr>
            </table>
            <div class="aviso ambar" *ngIf="cfg && calc.margenPct < +cfg.margenMinimoPct" style="margin-top:12px">
              El margen queda por debajo del mínimo configurado ({{ cfg.margenMinimoPct | num:1 }} %).</div>
          </div>
        </div>

        <div class="card">
          <div class="card-head"><h2>Detalle de <b>materiales</b></h2><button class="sec chico" (click)="agregarFila()">+ Agregar material</button></div>
          <div class="tabla-wrap">
            <table>
              <thead><tr><th style="min-width:340px">Materia prima</th><th class="num" style="width:140px">Cantidad</th><th>Unidad</th>
                <th class="num">Precio unit.</th><th class="num">Subtotal</th><th></th></tr></thead>
              <tbody>
                <tr *ngFor="let c of filas; let i = index">
                  <td><select [(ngModel)]="c.materiaPrimaId">
                    <option [ngValue]="null">— Elegí —</option>
                    <option *ngFor="let m of mps" [ngValue]="m.id">{{ m.codigo }} · {{ m.descripcion }}</option></select></td>
                  <td><input type="number" min="0" step="0.01" [(ngModel)]="c.cantidad" style="text-align:right"></td>
                  <td>{{ mp(c.materiaPrimaId)?.unidad || '' }}</td>
                  <td class="num">{{ mp(c.materiaPrimaId)?.precioUsd | dinero }}</td>
                  <td class="num"><strong>{{ (mp(c.materiaPrimaId)?.precioUsd || 0) * (c.cantidad || 0) | dinero }}</strong></td>
                  <td class="actions"><button class="icon-btn del" title="Quitar" aria-label="Quitar" (click)="filas.splice(i, 1)">
                    <svg width="16" height="16" viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2"><path d="M3 6h18"/><path d="M8 6V4h8v2"/><path d="M19 6l-1 14H6L5 6"/></svg></button></td>
                </tr>
              </tbody>
            </table>
            <div *ngIf="!filas.length" class="vacio">Agregá los materiales que lleva el equipo.</div>
          </div>
          <div class="modal-actions">
            <button class="ghost" (click)="cancelar()">Cancelar</button>
            <button (click)="guardar()" [disabled]="guardando">Guardar equipo</button>
          </div>
        </div>
      </ng-container>
    </div>
  `,
  styles: [`
    .foto { width: 240px; height: 190px; background: #F3F5F8; border-radius: 8px; display: flex; align-items: center; justify-content: center; overflow: hidden; }
    .foto img { max-width: 100%; max-height: 100%; object-fit: contain; }
    .desglose { font-size: 14px; }
    .desglose td { padding: 8px 4px; }
    .sec-file { display: inline-flex; align-items: center; gap: 8px; cursor: pointer; color: var(--azul); font-weight: 700; margin: 0; }
    .sec-file input { display: none; }
  `],
})
export class EquipoDetalleComponent implements OnInit, OnDestroy {
  id: number | null = null;
  e: Equipo | null = null;
  historial: CostoHist[] = [];
  categorias: Categoria[] = [];
  mps: MateriaPrima[] = [];
  cfg: Configuracion | null = null;
  fotoUrl: string | null = null;
  editando = false;
  f: EquipoRequest | null = null;
  filas: FilaComp[] = [];
  error = '';
  msg = '';
  guardando = false;

  constructor(private api: ApiService, public auth: AuthService, private route: ActivatedRoute, private router: Router) {}

  ngOnInit() {
    this.api.categorias().subscribe({ next: (c) => (this.categorias = c) });
    this.api.configuracion().subscribe({ next: (c) => (this.cfg = c) });
    if (this.auth.verCostos) this.api.materiasPrimas().subscribe({ next: (m) => (this.mps = m.filter((x) => x.activo)) });
    this.route.paramMap.subscribe((p) => {
      const id = p.get('id');
      this.id = id && id !== 'nuevo' ? +id : null;
      this.msg = '';
      if (this.id) this.cargar();
      else this.nuevo();
    });
  }

  ngOnDestroy() { this.liberarFoto(); }

  cargar() {
    if (!this.id) return;
    this.editando = false;
    this.api.equipo(this.id).subscribe({
      next: (e) => { this.e = e; this.cargarFoto(); },
      error: (err) => (this.error = errorDe(err)),
    });
    if (this.auth.verCostos) this.api.historialCosto(this.id).subscribe({ next: (h) => (this.historial = h) });
  }

  private cargarFoto() {
    this.liberarFoto();
    if (!this.e?.tieneFoto) return;
    this.api.fotoEquipo(this.e.id).subscribe({ next: (b) => (this.fotoUrl = URL.createObjectURL(b)) });
  }

  private liberarFoto() {
    if (this.fotoUrl) URL.revokeObjectURL(this.fotoUrl);
    this.fotoUrl = null;
  }

  nuevo() {
    this.e = null;
    this.editando = true;
    this.f = { codigo: '', nombre: '', categoriaId: null, descripcion: '', horasMo: 0, otrosCostos: 0, ggPct: null, margenPct: null, activo: true, componentes: [] };
    this.filas = [{ materiaPrimaId: null, cantidad: 1 }];
  }

  editar() {
    if (!this.e) return;
    const e = this.e;
    this.f = {
      codigo: e.codigo, nombre: e.nombre, categoriaId: e.categoriaId, descripcion: e.descripcion,
      horasMo: e.horasMo ?? 0, otrosCostos: e.otrosCostos ?? 0, ggPct: e.ggPct, margenPct: e.margenPct, activo: e.activo, componentes: [],
    };
    this.filas = e.componentes.map((c) => ({ materiaPrimaId: c.materiaPrimaId, cantidad: +c.cantidad }));
    this.editando = true;
  }

  cancelar() {
    if (this.id) { this.editando = false; this.error = ''; }
    else this.router.navigate(['/equipos']);
  }

  agregarFila() { this.filas.push({ materiaPrimaId: null, cantidad: 1 }); }

  mp(id: number | null): MateriaPrima | undefined {
    return id === null ? undefined : this.mps.find((m) => m.id === id);
  }

  get cat(): Categoria | undefined {
    return this.categorias.find((c) => c.id === this.f?.categoriaId);
  }

  /** Mismo cálculo que el backend (CostoService), para ver el precio mientras se edita. */
  get calc() {
    const f = this.f;
    const materiales = this.filas.reduce((s, c) => s + (this.mp(c.materiaPrimaId)?.precioUsd || 0) * (+c.cantidad || 0), 0);
    const mo = (+(f?.horasMo || 0)) * (+(this.cfg?.valorHoraMo || 0));
    const otros = +(f?.otrosCostos || 0);
    const ggPct = f?.ggPct !== null && f?.ggPct !== undefined && (f.ggPct as any) !== '' ? +f.ggPct : +(this.cat?.ggPct ?? 0);
    const margenPct = f?.margenPct !== null && f?.margenPct !== undefined && (f.margenPct as any) !== '' ? +f.margenPct : +(this.cat?.margenPct ?? 0);
    const directo = materiales + mo + otros;
    const gg = (directo * ggPct) / 100;
    const total = directo + gg;
    return { materiales, mo, otros, ggPct, gg, total, margenPct, venta: total * (1 + margenPct / 100) };
  }

  guardar() {
    if (!this.f) return;
    const vacio = (v: any) => v === null || v === undefined || v === '';
    const req: EquipoRequest = {
      ...this.f,
      ggPct: vacio(this.f.ggPct) ? null : +this.f.ggPct!,
      margenPct: vacio(this.f.margenPct) ? null : +this.f.margenPct!,
      componentes: this.filas.filter((c) => c.materiaPrimaId !== null && +c.cantidad > 0)
        .map((c) => ({ materiaPrimaId: c.materiaPrimaId as number, cantidad: +c.cantidad })),
    };
    this.guardando = true;
    this.error = '';
    this.api.guardarEquipo(this.id, req).subscribe({
      next: (e) => {
        this.guardando = false;
        this.msg = `Equipo ${e.codigo} guardado. Precio de venta: recalculado.`;
        if (this.id) this.cargar();
        else this.router.navigate(['/equipos', e.id]);
      },
      error: (err) => { this.guardando = false; this.error = errorDe(err); },
    });
  }

  duplicar() {
    if (!this.id) return;
    this.api.duplicarEquipo(this.id).subscribe({
      next: (e) => { this.router.navigate(['/equipos', e.id]); this.msg = 'Copia creada: cambiá el código y el nombre.'; },
      error: (err) => (this.error = errorDe(err)),
    });
  }

  subirFoto(ev: Event) {
    const files = (ev.target as HTMLInputElement).files;
    if (!files?.length || !this.id) return;
    this.api.subirFoto(this.id, files[0]).subscribe({
      next: () => { this.msg = 'Foto actualizada.'; this.cargar(); },
      error: (err) => (this.error = errorDe(err)),
    });
  }

  variacion(h: CostoHist): number {
    return h.costoAnterior ? ((h.costoNuevo - h.costoAnterior) * 100) / h.costoAnterior : 0;
  }
}
