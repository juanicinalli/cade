import { Component, OnInit } from '@angular/core';
import { CommonModule } from '@angular/common';
import { FormsModule } from '@angular/forms';
import { ApiService, Cliente } from '../api.service';
import { AuthService } from '../auth.service';
import { NumPipe, errorDe } from '../shared/moneda';

@Component({
  selector: 'app-clientes',
  standalone: true,
  imports: [CommonModule, FormsModule, NumPipe],
  template: `
    <div class="page">
      <div class="title-row">
        <div><span class="eyebrow">Comercial</span><h1>Clientes</h1></div>
        <div class="acciones"><button *ngIf="puedeEditar" (click)="nuevo()">Nuevo cliente</button></div>
      </div>
      <div *ngIf="msg" class="alert ok">{{ msg }}</div>
      <div *ngIf="error && !form" class="alert err">{{ error }}</div>

      <div class="card flush">
        <div class="filtros">
          <input type="search" [(ngModel)]="q" placeholder="Buscar por razón social, CUIT o localidad">
          <span class="muted">{{ filtrados.length }} clientes</span>
        </div>
        <div class="tabla-wrap">
          <table>
            <thead><tr>
              <th>Razón social</th><th>CUIT</th><th>Condición IVA</th><th>Contacto</th><th>Localidad</th>
              <th>Moneda</th><th class="num">Desc. habitual</th><th></th>
            </tr></thead>
            <tbody>
              <tr *ngFor="let c of filtrados">
                <td><strong>{{ c.razonSocial }}</strong><div class="muted" *ngIf="c.nombreFantasia">{{ c.nombreFantasia }}</div></td>
                <td>{{ c.cuit || '—' }}</td>
                <td>{{ c.condicionIva || '—' }}</td>
                <td>{{ c.contacto || '—' }}<div class="muted" *ngIf="c.email">{{ c.email }}</div></td>
                <td>{{ c.localidad || '—' }}<span class="muted" *ngIf="c.provincia">, {{ c.provincia }}</span></td>
                <td>{{ c.moneda }}</td>
                <td class="num">{{ c.descuentoPct | num:1 }} %</td>
                <td class="actions">
                  <button *ngIf="puedeEditar" class="icon-btn edit" title="Editar" aria-label="Editar" (click)="editar(c)">
                    <svg width="16" height="16" viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2"><path d="M12 20h9"/><path d="M16.5 3.5a2.1 2.1 0 0 1 3 3L7 19l-4 1 1-4Z"/></svg>
                  </button>
                </td>
              </tr>
            </tbody>
          </table>
          <div *ngIf="!filtrados.length" class="vacio">No hay clientes que coincidan.</div>
        </div>
      </div>
    </div>

    <div class="modal-overlay" *ngIf="form as f">
      <div class="modal ancho" role="dialog" aria-modal="true">
        <div class="modal-header">
          <h2>{{ f.id ? 'Editar' : 'Nuevo' }} <b>cliente</b></h2>
          <button class="modal-close" (click)="form = null" aria-label="Cerrar">×</button>
        </div>
        <div *ngIf="error" class="alert err">{{ error }}</div>
        <div class="form-grid">
          <div class="span-2"><label>Razón social *</label><input type="text" [(ngModel)]="f.razonSocial"></div>
          <div><label>Nombre de fantasía</label><input type="text" [(ngModel)]="f.nombreFantasia"></div>
          <div><label>CUIT</label><input type="text" [(ngModel)]="f.cuit" placeholder="30-12345678-9"></div>
          <div><label>Condición frente al IVA</label>
            <select [(ngModel)]="f.condicionIva">
              <option *ngFor="let o of condiciones" [ngValue]="o">{{ o }}</option>
            </select></div>
          <div><label>Contacto</label><input type="text" [(ngModel)]="f.contacto"></div>
          <div><label>Cargo</label><input type="text" [(ngModel)]="f.cargo"></div>
          <div><label>Email</label><input type="email" [(ngModel)]="f.email"></div>
          <div><label>Teléfono</label><input type="text" [(ngModel)]="f.telefono"></div>
          <div class="span-2"><label>Dirección</label><input type="text" [(ngModel)]="f.direccion"></div>
          <div><label>Localidad</label><input type="text" [(ngModel)]="f.localidad"></div>
          <div><label>Provincia</label><input type="text" [(ngModel)]="f.provincia"></div>
          <div><label>Moneda habitual</label>
            <select [(ngModel)]="f.moneda"><option value="USD">USD</option><option value="ARS">ARS</option></select></div>
          <div><label>Condición de pago</label><input type="text" [(ngModel)]="f.condicionPago" placeholder="50% anticipo, saldo contra entrega"></div>
          <div><label>Descuento habitual (%)</label><input type="number" min="0" max="100" step="0.5" [(ngModel)]="f.descuentoPct"></div>
          <div class="span-2"><label>Notas</label><textarea rows="3" [(ngModel)]="f.notas"></textarea></div>
        </div>
        <label class="chk"><input type="checkbox" [(ngModel)]="f.activo"> Activo</label>
        <div class="modal-actions">
          <button class="ghost" (click)="form = null">Cancelar</button>
          <button (click)="guardar()" [disabled]="guardando">Guardar</button>
        </div>
      </div>
    </div>
  `,
})
export class ClientesComponent implements OnInit {
  clientes: Cliente[] = [];
  q = '';
  form: Cliente | null = null;
  error = '';
  msg = '';
  guardando = false;
  condiciones = ['Responsable Inscripto', 'Monotributista', 'Exento', 'Consumidor Final'];

  constructor(private api: ApiService, private auth: AuthService) {}

  get puedeEditar() { return this.auth.tiene('ADMIN', 'COMERCIAL'); }

  ngOnInit() { this.cargar(); }

  cargar() {
    this.api.clientes().subscribe({ next: (c) => (this.clientes = c), error: (e) => (this.error = errorDe(e)) });
  }

  get filtrados(): Cliente[] {
    const q = this.q.trim().toLowerCase();
    if (!q) return this.clientes;
    return this.clientes.filter((c) =>
      [c.razonSocial, c.nombreFantasia, c.cuit, c.localidad].some((v) => (v || '').toLowerCase().includes(q)));
  }

  nuevo() {
    this.error = '';
    this.form = { razonSocial: '', moneda: 'USD', descuentoPct: 0, activo: true, condicionIva: 'Responsable Inscripto' };
  }

  editar(c: Cliente) {
    this.error = '';
    this.form = { ...c };
  }

  guardar() {
    if (!this.form) return;
    this.guardando = true;
    this.error = '';
    this.api.guardarCliente(this.form).subscribe({
      next: (c) => {
        this.guardando = false;
        this.msg = `Cliente "${c.razonSocial}" guardado.`;
        this.form = null;
        this.cargar();
      },
      error: (e) => { this.guardando = false; this.error = errorDe(e); },
    });
  }
}
