/** Reglas de clave para toda clave nueva (alta, reseteo, cambio y recuperación). */
export const CLAVE_MIN = 10;
/** BCrypt sólo usa los primeros 72 bytes. */
export const CLAVE_MAX = 72;

export const CLAVE_REGLAS_TEXTO =
  `Mínimo ${CLAVE_MIN} caracteres. Podés usar una frase fácil de recordar, por ejemplo tres palabras juntas.`;

/** Devuelve el mensaje de error, o null si la clave nueva es válida. */
export function validarClaveNueva(clave: string, confirmacion?: string): string | null {
  if (!clave) return 'Ingresá la clave nueva.';
  if (clave.length < CLAVE_MIN) return `La clave debe tener al menos ${CLAVE_MIN} caracteres.`;
  if (new TextEncoder().encode(clave).length > CLAVE_MAX) return `La clave no puede superar los ${CLAVE_MAX} caracteres.`;
  if (confirmacion !== undefined && clave !== confirmacion) return 'Las claves no coinciden.';
  return null;
}

/** Estilos de las pantallas públicas (mismo aspecto que el login). */
export const ESTILOS_PANTALLA_PUBLICA = `
  .login-wrap {
    position: fixed;
    inset: 0;
    display: flex;
    align-items: center;
    justify-content: center;
    padding: 24px;
    overflow: auto;
    background:
      linear-gradient(180deg, rgba(20,17,17,.92), rgba(20,17,17,.97)),
      radial-gradient(1200px 500px at 70% -10%, #3a3534 0%, #211e1e 60%, #161313 100%);
  }
  .login-card {
    width: 100%; max-width: 390px;
    border-top: 4px solid var(--accent);
    box-shadow: 0 18px 50px rgba(0,0,0,.45);
  }
  .login-logo { display: block; height: 44px; width: auto; margin-bottom: 18px; }
  .volver { display: block; margin-top: 16px; text-align: center; font-size: 13px; }
  .reglas { font-size: 13px; margin: 6px 0 0; }
`;
