import { Component, OnInit } from '@angular/core';
import { CommonModule } from '@angular/common';
import { FormsModule } from '@angular/forms';
import { RouterLink } from '@angular/router';
import { AuthService } from '../auth.service';
import { ESTILOS_PANTALLA_PUBLICA } from '../clave-reglas';

@Component({
  selector: 'app-recuperar',
  standalone: true,
  imports: [CommonModule, FormsModule, RouterLink],
  template: `
    <div class="login-wrap">
      <div class="card login-card">
        <img class="login-logo" src="assets/logo-cade.svg" alt="CADE Soluciones Innovadoras">
        <h1>Recuperar clave</h1>

        <ng-container *ngIf="disponible === null">
          <p class="muted">Cargando…</p>
        </ng-container>

        <!-- Sin correo configurado en el servidor -->
        <ng-container *ngIf="disponible === false">
          <p>La recuperación por correo no está disponible en este momento.</p>
          <p class="muted">Contactá a un administrador para que te asigne una clave nueva.</p>
        </ng-container>

        <ng-container *ngIf="disponible === true">
          <ng-container *ngIf="!enviado">
            <p class="muted">Ingresá tu email y, si corresponde a un usuario activo, te enviamos un enlace para elegir una clave nueva.</p>
            <div *ngIf="error" class="alert err">{{ error }}</div>
            <form (ngSubmit)="enviar()">
              <label>Email</label>
              <input type="email" name="email" [(ngModel)]="email" required autocomplete="username"
                     placeholder="usuario@cade.ar">
              <button type="submit" style="margin-top:16px; width:100%" [disabled]="cargando || !email">
                {{ cargando ? 'Enviando…' : 'Enviar enlace' }}
              </button>
            </form>
          </ng-container>

          <ng-container *ngIf="enviado">
            <div class="alert ok">{{ mensaje }}</div>
            <p class="muted">Revisá tu bandeja de entrada y la carpeta de spam. El enlace vale 30 minutos.</p>
          </ng-container>
        </ng-container>

        <a class="volver" routerLink="/login">Volver a iniciar sesión</a>
      </div>
    </div>
  `,
  styles: [ESTILOS_PANTALLA_PUBLICA],
})
export class RecuperarComponent implements OnInit {
  disponible: boolean | null = null;
  email = '';
  cargando = false;
  enviado = false;
  mensaje = '';
  error = '';

  constructor(private auth: AuthService) {}

  ngOnInit() {
    this.auth.configAuth().subscribe({
      next: (c) => (this.disponible = !!c.recuperoPorMail),
      // Si no se puede consultar, se asume deshabilitado: es lo más seguro para el usuario.
      error: () => (this.disponible = false),
    });
  }

  enviar() {
    if (!this.email) return;
    this.error = '';
    this.cargando = true;
    this.auth.recuperar(this.email.trim()).subscribe({
      next: (r) => {
        this.cargando = false;
        this.enviado = true;
        this.mensaje = r.mensaje;
      },
      error: (e) => {
        this.cargando = false;
        this.error = e?.error?.message || 'No se pudo procesar el pedido. Intentá de nuevo en unos minutos.';
      },
    });
  }
}
