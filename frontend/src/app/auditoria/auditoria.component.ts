import { Component, OnInit } from '@angular/core';
import { CommonModule } from '@angular/common';
import { FormsModule } from '@angular/forms';
import { ApiService, Auditoria, Usuario } from '../api.service';
import { FechaPipe, errorDe } from '../shared/moneda';

@Component({
  selector: 'app-auditoria',
  standalone: true,
  imports: [CommonModule, FormsModule, FechaPipe],
  template: `
    <div class="page">
      <div class="title-row">
        <div><span class="eyebrow">Seguridad</span><h1>Registro de <b>auditoría</b></h1></div>
      </div>
      <p class="muted" style="margin:0">Quién hizo qué y cuándo: altas, cambios de precio, importaciones, presupuestos y descargas.
        El registro no se puede editar ni borrar desde el sistema.</p>
      <div *ngIf="error" class="alert err">{{ error }}</div>

      <div class="card flush">
        <div class="filtros">
          <select [(ngModel)]="usuario" (ngModelChange)="buscar(0)">
            <option value="">Todos los usuarios</option>
            <option *ngFor="let u of usuarios" [value]="u.email">{{ u.nombre }} ({{ u.email }})</option>
          </select>
          <select [(ngModel)]="accion" (ngModelChange)="buscar(0)">
            <option value="">Todas las acciones</option>
            <option *ngFor="let a of acciones" [value]="a">{{ legible(a) }}</option>
          </select>
          <span class="muted">{{ total }} registros</span>
        </div>
        <div class="tabla-wrap">
          <table>
            <thead><tr><th>Fecha y hora</th><th>Usuario</th><th>Acción</th><th>Detalle</th></tr></thead>
            <tbody>
              <tr *ngFor="let r of filas">
                <td style="white-space:nowrap">{{ r.fecha | fecha:true }}</td>
                <td>{{ r.usuario }}</td>
                <td><span class="pill" [ngClass]="clase(r.accion)">{{ legible(r.accion) }}</span></td>
                <td>{{ r.detalle }}</td>
              </tr>
            </tbody>
          </table>
          <div *ngIf="!filas.length" class="vacio">Sin registros para ese filtro.</div>
        </div>
        <div class="filtros" style="border-bottom:0; justify-content:flex-end" *ngIf="paginas > 1">
          <button class="ghost chico" [disabled]="pagina === 0" (click)="buscar(pagina - 1)">Anterior</button>
          <span class="muted">Página {{ pagina + 1 }} de {{ paginas }}</span>
          <button class="ghost chico" [disabled]="pagina + 1 >= paginas" (click)="buscar(pagina + 1)">Siguiente</button>
        </div>
      </div>
    </div>
  `,
})
export class AuditoriaComponent implements OnInit {
  filas: Auditoria[] = [];
  usuarios: Usuario[] = [];
  acciones: string[] = [];
  usuario = '';
  accion = '';
  pagina = 0;
  paginas = 0;
  total = 0;
  error = '';

  constructor(private api: ApiService) {}

  ngOnInit() {
    this.api.listarUsuarios().subscribe({ next: (u) => (this.usuarios = u) });
    this.api.accionesAuditoria().subscribe({ next: (a) => (this.acciones = a) });
    this.buscar(0);
  }

  buscar(p: number) {
    this.api.auditoria(this.usuario, this.accion, p).subscribe({
      next: (r) => { this.filas = r.content; this.pagina = r.number; this.paginas = r.totalPages; this.total = r.totalElements; },
      error: (e) => (this.error = errorDe(e)),
    });
  }

  legible(a: string): string {
    const t = a.replace(/_/g, ' ').toLowerCase();
    return t.charAt(0).toUpperCase() + t.slice(1);
  }

  clase(a: string): string {
    if (a.includes('PRECIO') || a.includes('IMPORTACION') || a.includes('MARGEN')) return 'RECHAZADO';
    if (a.includes('PRESUPUESTO') || a.includes('PDF')) return 'ENVIADO';
    if (a.startsWith('ALTA')) return 'ACEPTADO';
    return 'gris';
  }
}
