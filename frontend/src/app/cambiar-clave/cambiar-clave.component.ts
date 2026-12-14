import { Component } from '@angular/core';
import { CommonModule } from '@angular/common';
import { FormsModule } from '@angular/forms';
import { Router } from '@angular/router';
import { AuthService } from '../auth.service';
import { CLAVE_REGLAS_TEXTO, validarClaveNueva } from '../clave-reglas';

@Component({
  selector: 'app-cambiar-clave',
  standalone: true,
  imports: [CommonModule, FormsModule],
  template: `
    <div class="card" style="max-width:480px">
      <h1>Cambiar mi clave</h1>
      <div *ngIf="obligatorio" class="alert err">Por seguridad, cambiá tu clave antes de continuar.</div>
      <p class="muted">{{ reglas }}</p>
      <p class="muted">Al cambiarla se cierran las demás sesiones abiertas con tu usuario; esta sigue activa.</p>
      <div *ngIf="msg" class="alert ok">{{ msg }}</div>
      <div *ngIf="error" class="alert err">{{ error }}</div>

      <form (ngSubmit)="guardar()">
        <label>Clave actual</label>
        <input type="password" name="actual" [(ngModel)]="actual" required autocomplete="current-password">
        <label>Clave nueva</label>
        <input type="password" name="nueva" [(ngModel)]="nueva" required autocomplete="new-password"
               placeholder="mínimo 10 caracteres">
        <label>Repetir clave nueva</label>
        <input type="password" name="confirmacion" [(ngModel)]="confirmacion" required autocomplete="new-password">
        <div style="margin-top:16px; display:flex; gap:8px">
          <button type="submit" [disabled]="cargando || !actual || !nueva || !confirmacion">
            {{ cargando ? 'Guardando…' : 'Guardar clave' }}
          </button>
          <button *ngIf="!obligatorio" type="button" class="sec" (click)="volver()">Volver</button>
        </div>
      </form>
    </div>
  `,
})
export class CambiarClaveComponent {
  reglas = CLAVE_REGLAS_TEXTO;
  actual = '';
  nueva = '';
  confirmacion = '';
  cargando = false;
  msg = '';
  error = '';

  constructor(private auth: AuthService, private router: Router) {}

  /** Clave temporal: no se puede salir de esta pantalla hasta cambiarla. */
  get obligatorio(): boolean {
    return this.auth.debeCambiarClave;
  }

  guardar() {
    this.error = ''; this.msg = '';
    const problema = validarClaveNueva(this.nueva, this.confirmacion);
    if (problema) {
      this.error = problema;
      return;
    }
    this.cargando = true;
    const eraObligatorio = this.obligatorio;
    this.auth.cambiarClave(this.actual, this.nueva).subscribe({
      next: () => {
        this.cargando = false;
        this.msg = 'Tu clave fue actualizada.';
        this.actual = this.nueva = this.confirmacion = '';
        // Liberada la sesión (el servidor devolvió una sesión nueva sin la marca): ya puede navegar.
        if (eraObligatorio) this.router.navigate(['/inicio']);
      },
      error: (e) => {
        this.cargando = false;
        this.error = e?.error?.message || 'No se pudo cambiar la clave';
      },
    });
  }

  volver() {
    this.router.navigate(['/inicio']);
  }
}
