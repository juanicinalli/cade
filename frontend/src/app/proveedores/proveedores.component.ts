import { Component, OnInit } from '@angular/core';
import { CommonModule } from '@angular/common';
import { FormsModule } from '@angular/forms';
import { RouterLink } from '@angular/router';
import { ApiService, Proveedor } from '../api.service';
import { errorDe } from '../shared/moneda';

@Component({
  selector: 'app-proveedores',
  standalone: true,
  imports: [CommonModule, FormsModule, RouterLink],
  template: `
    <div class="page">
      <div class="title-row">
        <div><span class="eyebrow">Compras</span><h1>Proveedores</h1></div>
        <div class="acciones">
          <button class="sec" routerLink="/importar">Importar lista</button>
          <button (click)="nuevo()">Nuevo proveedor</button>
        </div>
      </div>
      <p class="muted" style="margin:0">Cada proveedor guarda el formato de su lista de precios (qué columna trae el código y cuál el precio),
        así la importación lo lee solo todos los meses.</p>
      <div *ngIf="msg" class="alert ok">{{ msg }}</div>
      <div *ngIf="error && !form" class="alert err">{{ error }}</div>

      <div class="card flush">
        <div class="tabla-wrap">
          <table>
            <thead><tr>
              <th>Razón social</th><th>Rubro</th><th>Contacto</th><th>Moneda de lista</th>
              <th>Formato de la lista</th><th class="center">Estado</th><th></th>
            </tr></thead>
            <tbody>
              <tr *ngFor="let p of proveedores">
                <td><strong>{{ p.razonSocial }}</strong><div class="muted" *ngIf="p.cuit">CUIT {{ p.cuit }}</div></td>
                <td>{{ p.rubro || '—' }}</td>
                <td>{{ p.contacto || '—' }}<div class="muted">{{ p.email || p.telefono }}</div></td>
                <td>{{ p.monedaLista }}{{ p.preciosConIva ? ' · con IVA' : '' }}</td>
                <td class="muted">Código en <strong>{{ p.colCodigo }}</strong>, precio en <strong>{{ p.colPrecio }}</strong>, desde fila {{ p.filaInicio }}</td>
                <td class="center"><span class="pill" [class.ACEPTADO]="p.activo" [class.gris]="!p.activo">{{ p.activo ? 'Activo' : 'Inactivo' }}</span></td>
                <td class="actions">
                  <button class="icon-btn edit" title="Editar" aria-label="Editar" (click)="editar(p)">
                    <svg width="16" height="16" viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2"><path d="M12 20h9"/><path d="M16.5 3.5a2.1 2.1 0 0 1 3 3L7 19l-4 1 1-4Z"/></svg>
                  </button>
                </td>
              </tr>
            </tbody>
          </table>
        </div>
      </div>
    </div>

    <div class="modal-overlay" *ngIf="form as f">
      <div class="modal ancho" role="dialog" aria-modal="true">
        <div class="modal-header">
          <h2>{{ f.id ? 'Editar' : 'Nuevo' }} <b>proveedor</b></h2>
          <button class="modal-close" (click)="form = null" aria-label="Cerrar">×</button>
        </div>
        <div *ngIf="error" class="alert err">{{ error }}</div>
        <div class="form-grid">
          <div class="span-2"><label>Razón social *</label><input type="text" [(ngModel)]="f.razonSocial"></div>
          <div><label>CUIT</label><input type="text" [(ngModel)]="f.cuit"></div>
          <div><label>Rubro</label><input type="text" [(ngModel)]="f.rubro" placeholder="Aceros, motores, bulonería..."></div>
          <div><label>Contacto</label><input type="text" [(ngModel)]="f.contacto"></div>
          <div><label>Email</label><input type="email" [(ngModel)]="f.email"></div>
          <div><label>Teléfono</label><input type="text" [(ngModel)]="f.telefono"></div>
        </div>
        <h3 style="margin-top:20px">Formato de la lista de precios</h3>
        <div class="form-grid">
          <div><label>Moneda de la lista</label>
            <select [(ngModel)]="f.monedaLista"><option value="USD">USD</option><option value="ARS">ARS</option></select></div>
          <div><label>Columna del código *</label><input type="text" maxlength="3" [(ngModel)]="f.colCodigo"></div>
          <div><label>Columna de la descripción</label><input type="text" maxlength="3" [(ngModel)]="f.colDescripcion"></div>
          <div><label>Columna del precio *</label><input type="text" maxlength="3" [(ngModel)]="f.colPrecio"></div>
          <div><label>Primera fila con datos</label><input type="number" min="1" [(ngModel)]="f.filaInicio"></div>
        </div>
        <label class="chk"><input type="checkbox" [(ngModel)]="f.preciosConIva"> La lista trae precios con IVA (se guardan sin IVA)</label>
        <label class="chk"><input type="checkbox" [(ngModel)]="f.activo"> Activo</label>
        <div class="modal-actions">
          <button class="ghost" (click)="form = null">Cancelar</button>
          <button (click)="guardar()" [disabled]="guardando">Guardar</button>
        </div>
      </div>
    </div>
  `,
})
export class ProveedoresComponent implements OnInit {
  proveedores: Proveedor[] = [];
  form: Proveedor | null = null;
  error = '';
  msg = '';
  guardando = false;

  constructor(private api: ApiService) {}

  ngOnInit() { this.cargar(); }

  cargar() {
    this.api.proveedores().subscribe({ next: (p) => (this.proveedores = p), error: (e) => (this.error = errorDe(e)) });
  }

  nuevo() {
    this.error = '';
    this.form = { razonSocial: '', monedaLista: 'USD', colCodigo: 'A', colDescripcion: 'B', colPrecio: 'C', filaInicio: 2, preciosConIva: false, activo: true };
  }

  editar(p: Proveedor) { this.error = ''; this.form = { ...p }; }

  guardar() {
    if (!this.form) return;
    this.guardando = true;
    this.error = '';
    this.api.guardarProveedor(this.form).subscribe({
      next: (p) => { this.guardando = false; this.msg = `Proveedor "${p.razonSocial}" guardado.`; this.form = null; this.cargar(); },
      error: (e) => { this.guardando = false; this.error = errorDe(e); },
    });
  }
}
