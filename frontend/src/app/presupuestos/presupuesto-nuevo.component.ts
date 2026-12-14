import { Component, OnInit } from '@angular/core';
import { CommonModule } from '@angular/common';
import { FormsModule } from '@angular/forms';
import { Router, RouterLink } from '@angular/router';
import { ApiService, Cliente, Configuracion, Equipo, PresupuestoRequest } from '../api.service';
import { NumPipe, errorDe, numero } from '../shared/moneda';

interface Linea { equipoId: number | null; cantidad: number; }

@Component({
  selector: 'app-presupuesto-nuevo',
  standalone: true,
  imports: [CommonModule, FormsModule, RouterLink, NumPipe],
  template: `
    <div class="page">
      <div class="title-row">
        <div><span class="eyebrow"><a routerLink="/presupuestos">Presupuestos</a> · N° {{ proximoNumero }}</span>
          <h1>Nuevo <b>presupuesto</b></h1></div>
      </div>
      <div *ngIf="error" class="alert err">{{ error }}</div>

      <div class="grid-2">
        <div class="page">
          <div class="card">
            <h2><b>Cliente</b> y condiciones</h2>
            <div class="form-grid">
              <div class="span-2"><label>Cliente *</label>
                <select [(ngModel)]="r.clienteId" (ngModelChange)="elegirCliente()">
                  <option [ngValue]="null">— Elegí el cliente —</option>
                  <option *ngFor="let c of clientes" [ngValue]="c.id">{{ c.razonSocial }}</option>
                </select>
                <div class="hint" *ngIf="cliente as c">{{ c.cuit ? 'CUIT ' + c.cuit + ' · ' : '' }}{{ c.condicionIva }}{{ c.localidad ? ' · ' + c.localidad : '' }}</div>
              </div>
              <div><label>Moneda del presupuesto</label>
                <select [(ngModel)]="r.moneda"><option value="USD">Dólares (USD)</option><option value="ARS">Pesos (ARS)</option></select>
                <div class="hint" *ngIf="r.moneda === 'ARS' && cfg">A $ {{ cfg.cotizacionDolar | num:2 }} ({{ cfg.fuenteCotizacion }})</div></div>
              <div><label>Descuento (%)</label><input type="number" min="0" max="100" step="0.5" [(ngModel)]="r.descuentoPct"></div>
              <div><label>Validez de la oferta (días)</label><input type="number" min="1" [(ngModel)]="r.validezDias"></div>
              <div><label>Plazo de entrega</label><input type="text" [(ngModel)]="r.plazoEntrega" placeholder="45 días hábiles"></div>
              <div class="span-2"><label>Condición de pago</label><input type="text" [(ngModel)]="r.condicionPago" placeholder="50% anticipo, saldo contra entrega"></div>
              <div class="span-2"><label>Observaciones</label><textarea rows="3" [(ngModel)]="r.observaciones"></textarea></div>
            </div>
          </div>

          <div class="card">
            <div class="card-head"><h2><b>Equipos</b></h2><button class="sec chico" (click)="lineas.push({ equipoId: null, cantidad: 1 })">+ Agregar equipo</button></div>
            <div class="tabla-wrap">
              <table>
                <thead><tr><th style="min-width:320px">Equipo</th><th class="num" style="width:110px">Cant.</th><th class="num">Precio unit.</th><th class="num">Subtotal</th><th></th></tr></thead>
                <tbody>
                  <tr *ngFor="let l of lineas; let i = index">
                    <td><select [(ngModel)]="l.equipoId">
                      <option [ngValue]="null">— Elegí —</option>
                      <option *ngFor="let e of equipos" [ngValue]="e.id">{{ e.codigo }} · {{ e.nombre }}</option></select></td>
                    <td><input type="number" min="1" step="1" [(ngModel)]="l.cantidad" style="text-align:right"></td>
                    <td class="num">{{ fmt(precio(l)) }}</td>
                    <td class="num"><strong>{{ fmt(precio(l) * (+l.cantidad || 0)) }}</strong></td>
                    <td class="actions"><button class="icon-btn del" title="Quitar" aria-label="Quitar" (click)="lineas.splice(i, 1)">
                      <svg width="16" height="16" viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2"><path d="M3 6h18"/><path d="M8 6V4h8v2"/><path d="M19 6l-1 14H6L5 6"/></svg></button></td>
                  </tr>
                </tbody>
              </table>
            </div>
            <p class="muted">Los precios son los de venta vigentes de cada equipo y quedan fijos en el presupuesto.</p>
          </div>
        </div>

        <div class="card" style="position:sticky; top:90px">
          <h2><b>Resumen</b></h2>
          <table>
            <tr><td>Subtotal</td><td class="num">{{ fmt(subtotal) }}</td></tr>
            <tr *ngIf="+r.descuentoPct"><td>Descuento {{ r.descuentoPct | num:1 }} %</td><td class="num">− {{ fmt(descuento) }}</td></tr>
            <tr><td>IVA {{ (cfg?.ivaPct || 0) | num:1 }} %</td><td class="num">{{ fmt(iva) }}</td></tr>
            <tr class="total"><td>Total {{ r.moneda }}</td><td class="num">{{ fmt(total) }}</td></tr>
          </table>
          <div class="modal-actions" style="flex-direction:column; align-items:stretch">
            <button (click)="guardar()" [disabled]="guardando || !r.clienteId || !lineasValidas.length">
              {{ guardando ? 'Guardando…' : 'Guardar y ver PDF' }}</button>
            <button class="ghost" routerLink="/presupuestos">Cancelar</button>
          </div>
        </div>
      </div>
    </div>
  `,
})
export class PresupuestoNuevoComponent implements OnInit {
  clientes: Cliente[] = [];
  equipos: Equipo[] = [];
  cfg: Configuracion | null = null;
  lineas: Linea[] = [{ equipoId: null, cantidad: 1 }];
  r: PresupuestoRequest = { clienteId: null, moneda: 'USD', descuentoPct: 0, validezDias: 15, plazoEntrega: '', condicionPago: '', observaciones: '', items: [] };
  error = '';
  guardando = false;

  constructor(private api: ApiService, private router: Router) {}

  ngOnInit() {
    this.api.clientes().subscribe({ next: (c) => (this.clientes = c.filter((x) => x.activo)) });
    this.api.equipos().subscribe({ next: (e) => (this.equipos = e.filter((x) => x.activo)) });
    this.api.configuracion().subscribe({ next: (c) => { this.cfg = c; this.r.validezDias = c.validezDias; } });
  }

  get proximoNumero(): string {
    return this.cfg ? `${this.cfg.puntoVenta}-${String(this.cfg.proximoNumero).padStart(5, '0')}` : '';
  }

  get cliente(): Cliente | undefined {
    return this.clientes.find((c) => c.id === this.r.clienteId);
  }

  elegirCliente() {
    const c = this.cliente;
    if (!c) return;
    this.r.moneda = c.moneda || 'USD';
    this.r.descuentoPct = +c.descuentoPct || 0;
    if (c.condicionPago) this.r.condicionPago = c.condicionPago;
  }

  precio(l: Linea): number {
    return +(this.equipos.find((e) => e.id === l.equipoId)?.precioVenta || 0);
  }

  get lineasValidas(): Linea[] {
    return this.lineas.filter((l) => l.equipoId !== null && +l.cantidad > 0);
  }

  get subtotal() { return this.lineasValidas.reduce((s, l) => s + this.precio(l) * +l.cantidad, 0); }
  get descuento() { return (this.subtotal * (+this.r.descuentoPct || 0)) / 100; }
  get iva() { return ((this.subtotal - this.descuento) * +(this.cfg?.ivaPct || 0)) / 100; }
  get total() { return this.subtotal - this.descuento + this.iva; }

  /** Importes en la moneda elegida para el presupuesto. */
  fmt(usd: number): string {
    if (this.r.moneda === 'ARS' && this.cfg) return '$ ' + numero(usd * +this.cfg.cotizacionDolar, 0);
    return 'USD ' + numero(usd, 2);
  }

  guardar() {
    this.guardando = true;
    this.error = '';
    const req = { ...this.r, items: this.lineasValidas.map((l) => ({ equipoId: l.equipoId as number, cantidad: +l.cantidad })) };
    this.api.crearPresupuesto(req).subscribe({
      next: (p) => this.router.navigate(['/presupuestos', p.id], { queryParams: { pdf: 1 } }),
      error: (e) => { this.guardando = false; this.error = errorDe(e); },
    });
  }
}
