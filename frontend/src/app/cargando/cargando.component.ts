import { Component, Input } from '@angular/core';
import { CommonModule } from '@angular/common';

/**
 * Indicador de carga de marca: el ventilador del logo girando.
 *  - chico: solo el ícono, en línea (botones y zonas chicas).
 *  - mediano: ícono + nombre de la marca + mensaje (secciones).
 *  - pantalla: cubre la página con un velo suave (esperas largas).
 */
@Component({
  selector: 'app-cargando',
  standalone: true,
  imports: [CommonModule],
  template: `
    <div class="cargando" [ngClass]="tamano" role="status" aria-live="polite"
         [attr.aria-label]="mensaje || 'Cargando…'">
      <div class="caja">
        <div class="marca">
          <img class="icono" src="assets/logo-icono.png" alt="">
          <img class="texto" *ngIf="tamano !== 'chico'" src="assets/logo-texto.png" alt="">
        </div>
        <p class="mensaje" *ngIf="mensaje && tamano !== 'chico'">{{ mensaje }}</p>
      </div>
    </div>
  `,
  styles: [`
    :host { display: contents; }
    .cargando { font-family: var(--cuerpo); color: var(--texto); }
    .marca { display: flex; align-items: center; gap: 10px; }
    .icono {
      display: block; flex: none;
      animation: cargando-giro 1.2s linear infinite;
      will-change: transform;
    }
    .texto { display: block; height: 100%; width: auto; }
    .mensaje { margin: 0; color: var(--muted); font-size: 14px; text-align: center; }

    /* chico: en línea, solo el ícono */
    .chico { display: inline-flex; vertical-align: middle; }
    .chico .icono { width: 18px; height: 18px; }

    /* mediano: ícono + marca + mensaje, centrado en su sección */
    .mediano { display: flex; justify-content: center; padding: 20px 12px; }
    .mediano .caja { display: flex; flex-direction: column; align-items: center; gap: 12px; }
    .mediano .icono { width: 44px; height: 44px; }
    .mediano .texto { height: 44px; }

    /* pantalla: velo que cubre toda la página */
    .pantalla {
      position: fixed; inset: 0; z-index: 2000;
      display: flex; align-items: center; justify-content: center;
      background: rgba(243, 244, 246, 0.82);
      backdrop-filter: blur(2px);
    }
    .pantalla .caja {
      display: flex; flex-direction: column; align-items: center; gap: 14px;
      background: var(--card); border: 1px solid var(--borde); border-radius: 12px;
      padding: 28px 36px; max-width: 90vw;
      box-shadow: 0 10px 30px rgba(33, 30, 30, 0.18);
    }
    .pantalla .icono { width: 56px; height: 56px; }
    .pantalla .texto { height: 56px; }
    .pantalla .mensaje { color: var(--texto); font-size: 15px; }

    @keyframes cargando-giro { to { transform: rotate(360deg); } }
    @keyframes cargando-pulso { 0%, 100% { opacity: 1; } 50% { opacity: 0.35; } }

    /* Sin movimiento: no gira, solo late suavemente. */
    @media (prefers-reduced-motion: reduce) {
      .icono { animation: cargando-pulso 1.6s ease-in-out infinite; will-change: opacity; }
    }
  `],
})
export class CargandoComponent {
  @Input() mensaje = '';
  @Input() tamano: 'chico' | 'mediano' | 'pantalla' = 'mediano';
}
