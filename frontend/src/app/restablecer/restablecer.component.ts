import { Component, OnInit } from '@angular/core';
import { CommonModule } from '@angular/common';
import { FormsModule } from '@angular/forms';
import { ActivatedRoute, Router, RouterLink } from '@angular/router';
import { AuthService } from '../auth.service';
import { CLAVE_REGLAS_TEXTO, ESTILOS_PANTALLA_PUBLICA, validarClaveNueva } from '../clave-reglas';

@Component({
  selector: 'app-restablecer',
  standalone: true,
  imports: [CommonModule, FormsModule, RouterLink],
  template: `
    <div class="login-wrap">
      <div class="card login-card">
        <img class="login-logo" src="assets/logo-cade.svg" alt="CADE Soluciones Innovadoras">
        <h1>Elegir clave nueva</h1>

        <ng-container *ngIf="!token">
          <div class="alert err">El enlace no es válido. Pedí uno nuevo desde "¿Olvidaste tu clave?".</div>
          <a class="volver" routerLink="/recuperar">Pedir un enlace nuevo</a>
        </ng-container>

        <ng-container *ngIf="token && !listo">
          <p class="muted reglas">{{ reglas }}</p>
          <div *ngIf="error" class="alert err">{{ error }}</div>
          <form (ngSubmit)="guardar()">
            <label>Clave nueva</label>
            <input type="password" name="password" [(ngModel)]="password" required
                   autocomplete="new-password" [placeholder]="'mínimo 10 caracteres'">
            <label>Repetir clave nueva</label>
            <input type="password" name="confirmacion" [(ngModel)]="confirmacion" required
                   autocomplete="new-password">
            <button type="submit" style="margin-top:16px; width:100%"
                    [disabled]="cargando || !password || !confirmacion">
              {{ cargando ? 'Guardando…' : 'Guardar clave' }}
            </button>
          </form>
          <a *ngIf="enlaceVencido" class="volver" routerLink="/recuperar">Pedir un enlace nuevo</a>
        </ng-container>

        <ng-container *ngIf="listo">
          <div class="alert ok">{{ mensaje }}</div>
          <button style="width:100%" (click)="irAlLogin()">Ir a iniciar sesión</button>
        </ng-container>
      </div>
    </div>
  `,
  styles: [ESTILOS_PANTALLA_PUBLICA],
})
export class RestablecerComponent implements OnInit {
  reglas = CLAVE_REGLAS_TEXTO;
  token = '';
  password = '';
  confirmacion = '';
  cargando = false;
  listo = false;
  enlaceVencido = false;
  mensaje = '';
  error = '';

  constructor(private auth: AuthService, private route: ActivatedRoute, private router: Router) {}

  ngOnInit() {
    this.token = this.route.snapshot.queryParamMap.get('token') ?? '';
  }

  guardar() {
    this.error = '';
    const problema = validarClaveNueva(this.password, this.confirmacion);
    if (problema) {
      this.error = problema;
      return;
    }
    this.cargando = true;
    this.auth.restablecer(this.token, this.password).subscribe({
      next: (r) => {
        this.cargando = false;
        this.listo = true;
        this.mensaje = r.mensaje;
      },
      error: (e) => {
        this.cargando = false;
        this.error = e?.error?.message || 'No se pudo guardar la clave. Intentá de nuevo.';
        // Un 400 con enlace inválido no se arregla reintentando: ofrecer pedir otro.
        this.enlaceVencido = e?.status === 400 && /enlace/i.test(this.error);
      },
    });
  }

  irAlLogin() {
    this.router.navigate(['/login']);
  }
}
