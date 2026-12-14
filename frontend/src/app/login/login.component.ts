import { Component } from '@angular/core';
import { CommonModule } from '@angular/common';
import { FormsModule } from '@angular/forms';
import { ActivatedRoute, Router, RouterLink } from '@angular/router';
import { AuthService } from '../auth.service';

@Component({
  selector: 'app-login',
  standalone: true,
  imports: [CommonModule, FormsModule, RouterLink],
  template: `
    <div class="login-wrap">
      <div class="card login-card">
        <img class="login-logo" src="assets/logo-cade.svg" alt="CADE Soluciones Innovadoras">
        <h1>Iniciar sesión</h1>
        <p class="muted">Ingresá con tu usuario para acceder al sistema de costos y presupuestos.</p>

        <div *ngIf="error" class="alert err">{{ error }}</div>

        <form (ngSubmit)="entrar()" #f="ngForm">
          <label>Email</label>
          <input type="email" name="email" [(ngModel)]="email" required autocomplete="username"
                 placeholder="usuario@cade.ar">

          <label>Clave</label>
          <input type="password" name="password" [(ngModel)]="password" required
                 autocomplete="current-password" placeholder="••••••••">

          <button type="submit" style="margin-top:16px; width:100%"
                  [disabled]="cargando || !email || !password">
            {{ cargando ? 'Ingresando…' : 'Ingresar' }}
          </button>
        </form>
        <a class="olvide" routerLink="/recuperar">¿Olvidaste tu clave?</a>
      </div>
    </div>
  `,
  styles: [`
    .login-wrap {
      position: fixed;
      inset: 0;
      display: flex;
      align-items: center;
      justify-content: center;
      padding: 24px;
      overflow: auto;
      background: linear-gradient(160deg, #00355E 0%, #00284a 55%, #001b33 100%);
    }
    .login-card {
      width: 100%; max-width: 390px;
      border-top: 4px solid var(--accent);
      box-shadow: 0 18px 50px rgba(0,0,0,.45);
    }
    .olvide { display: block; margin-top: 16px; text-align: center; font-size: 13px; }
    .login-logo { display: block; height: 44px; width: auto; margin-bottom: 18px; }
  `],
})
export class LoginComponent {
  email = '';
  password = '';
  error = '';
  cargando = false;

  constructor(private auth: AuthService, private router: Router, route: ActivatedRoute) {
    // El interceptor manda acá con ?motivo=sesion cuando el servidor rechaza el token
    // (vencido, o cerrado porque se cambió la clave).
    if (route.snapshot.queryParamMap.get('motivo') === 'sesion')
      this.error = 'Tu sesión se cerró (venció o se cambió la clave). Ingresá nuevamente.';
  }

  entrar() {
    if (!this.email || !this.password) return;
    this.error = '';
    this.cargando = true;
    this.auth.login(this.email.trim(), this.password).subscribe({
      next: () => {
        this.cargando = false;
        // Con clave temporal el guard también redirige, pero se evita un salto de más.
        this.router.navigate([this.auth.debeCambiarClave ? '/cambiar-clave' : '/inicio']);
      },
      error: (e) => {
        this.cargando = false;
        // 429: demasiados intentos fallidos; el servidor manda el texto, con uno de respaldo
        // por si un proxy intermedio lo reemplaza.
        this.error = e?.status === 429
          ? (e?.error?.message || 'Demasiados intentos. Probá de nuevo en unos minutos.')
          : (e?.error?.message || 'Email o clave incorrectos');
      },
    });
  }
}
