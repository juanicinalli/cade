import { Component, OnDestroy, OnInit } from '@angular/core';
import { CommonModule } from '@angular/common';
import { ActivatedRoute, RouterLink } from '@angular/router';
import { DomSanitizer, SafeResourceUrl } from '@angular/platform-browser';
import { ApiService, Presupuesto } from '../api.service';
import { AuthService } from '../auth.service';
import { FechaPipe, NumPipe, errorDe, numero } from '../shared/moneda';

@Component({
  selector: 'app-presupuesto-detalle',
  standalone: true,
  imports: [CommonModule, RouterLink, FechaPipe, NumPipe],
  template: `
    <div class="page" *ngIf="p">
      <div class="title-row">
        <div><span class="eyebrow"><a routerLink="/presupuestos">Presupuestos</a> · {{ p.fecha | fecha }}</span>
          <h1>Presupuesto <b>{{ p.numero }}</b> <span class="pill {{ p.estado }}" style="vertical-align:middle">{{ p.estado | titlecase }}</span></h1></div>
        <div class="acciones">
          <ng-container *ngIf="auth.tiene('ADMIN','COMERCIAL')">
            <button class="ghost" *ngIf="p.estado === 'BORRADOR'" (click)="estado('ENVIADO')">Marcar enviado</button>
            <button class="ghost" *ngIf="p.estado === 'ENVIADO'" (click)="estado('ACEPTADO')">Aceptado</button>
            <button class="ghost" *ngIf="p.estado === 'ENVIADO'" (click)="estado('RECHAZADO')">Rechazado</button>
          </ng-container>
          <button (click)="descargar()">Descargar PDF</button>
        </div>
      </div>
      <div *ngIf="error" class="alert err">{{ error }}</div>

      <div class="grid-2">
        <div class="card flush">
          <div class="card-head"><h2>{{ p.cliente }}</h2><span class="muted">Emitió {{ p.usuario }}</span></div>
          <div class="tabla-wrap">
            <table>
              <thead><tr><th>Código</th><th>Equipo</th><th class="num">Cant.</th><th class="num">Precio unit.</th><th class="num">Subtotal</th></tr></thead>
              <tbody>
                <tr *ngFor="let i of p.items">
                  <td class="code">{{ i.codigo }}</td><td>{{ i.descripcion }}</td><td class="num">{{ i.cantidad | num:0 }}</td>
                  <td class="num">{{ fmt(i.precioUnit) }}</td><td class="num"><strong>{{ fmt(i.subtotal) }}</strong></td>
                </tr>
                <tr><td colspan="4" class="num">Subtotal</td><td class="num">{{ fmt(p.subtotal) }}</td></tr>
                <tr *ngIf="+p.descuento"><td colspan="4" class="num">Descuento {{ p.descuentoPct | num:1 }} %</td><td class="num">− {{ fmt(p.descuento) }}</td></tr>
                <tr><td colspan="4" class="num">IVA {{ p.ivaPct | num:1 }} %</td><td class="num">{{ fmt(p.iva) }}</td></tr>
                <tr class="total"><td colspan="4" class="num">TOTAL {{ p.moneda }}</td><td class="num">{{ fmt(p.total) }}</td></tr>
              </tbody>
            </table>
          </div>
        </div>
        <div class="card">
          <h2><b>Condiciones</b></h2>
          <p><span class="muted">Validez:</span> {{ p.validezDias }} días</p>
          <p><span class="muted">Plazo de entrega:</span> {{ p.plazoEntrega || '—' }}</p>
          <p><span class="muted">Pago:</span> {{ p.condicionPago || '—' }}</p>
          <p *ngIf="p.moneda === 'ARS'"><span class="muted">Cotización:</span> $ {{ p.cotizacion | num:2 }}</p>
          <p *ngIf="p.observaciones"><span class="muted">Observaciones:</span> {{ p.observaciones }}</p>
        </div>
      </div>

      <div class="card" *ngIf="pdfUrl">
        <div class="card-head"><h2>Vista del <b>PDF</b></h2><span class="muted">Formato provisorio: se reemplaza por el modelo de CADE</span></div>
        <iframe [src]="pdfUrl" title="PDF del presupuesto" style="width:100%; height:820px; border:1px solid var(--borde); border-radius:8px"></iframe>
      </div>
    </div>
  `,
})
export class PresupuestoDetalleComponent implements OnInit, OnDestroy {
  p: Presupuesto | null = null;
  pdfUrl: SafeResourceUrl | null = null;
  private blobUrl: string | null = null;
  private blob: Blob | null = null;
  error = '';

  constructor(private api: ApiService, public auth: AuthService, private route: ActivatedRoute, private san: DomSanitizer) {}

  ngOnInit() {
    const id = +this.route.snapshot.paramMap.get('id')!;
    this.api.presupuesto(id).subscribe({
      next: (p) => { this.p = p; this.verPdf(); },
      error: (e) => (this.error = errorDe(e)),
    });
  }

  ngOnDestroy() { if (this.blobUrl) URL.revokeObjectURL(this.blobUrl); }

  fmt(usd: number): string {
    if (!this.p) return '';
    if (this.p.moneda === 'ARS') return '$ ' + numero(usd * +this.p.cotizacion, 0);
    return 'USD ' + numero(usd, 2);
  }

  verPdf() {
    if (!this.p) return;
    this.api.pdf(this.p.id).subscribe({
      next: (b) => {
        this.blob = b;
        if (this.blobUrl) URL.revokeObjectURL(this.blobUrl);
        this.blobUrl = URL.createObjectURL(b);
        this.pdfUrl = this.san.bypassSecurityTrustResourceUrl(this.blobUrl);
      },
      error: (e) => (this.error = errorDe(e)),
    });
  }

  descargar() {
    if (this.blob && this.p) ApiService.descargar(this.blob, `Presupuesto-CADE-${this.p.numero}.pdf`);
  }

  estado(e: string) {
    if (!this.p) return;
    this.api.cambiarEstado(this.p.id, e).subscribe({ next: (p) => (this.p = p), error: (err) => (this.error = errorDe(err)) });
  }
}
