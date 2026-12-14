package com.snap.cade.service;

import java.time.Clock;
import java.time.Duration;
import java.util.ArrayDeque;
import java.util.Deque;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

/**
 * Limitador de ventana deslizante en memoria: como maximo {@code max} intentos por clave
 * dentro de {@code ventana}. Se pierde al reiniciar y no se comparte entre instancias:
 * alcanza para frenar abuso desde un backend unico.
 */
public class RateLimiter {

    private static final int PURGAR_DESDE = 10_000;

    private final int max;
    private final Duration ventana;
    private final Clock clock;
    private final Map<String, Deque<Long>> intentos = new ConcurrentHashMap<>();

    public RateLimiter(int max, Duration ventana, Clock clock) {
        this.max = max;
        this.ventana = ventana;
        this.clock = clock;
    }

    /** Registra un intento. Devuelve false si la clave ya agoto su cupo en la ventana. */
    public boolean intentar(String clave) {
        long ahora = clock.millis();
        long desde = ahora - ventana.toMillis();
        if (intentos.size() > PURGAR_DESDE) purgar(desde);

        boolean[] permitido = {false};
        intentos.compute(clave, (k, cola) -> {
            Deque<Long> q = cola != null ? cola : new ArrayDeque<>();
            while (!q.isEmpty() && q.peekFirst() <= desde) q.pollFirst();
            if (q.size() < max) {
                q.addLast(ahora);
                permitido[0] = true;
            }
            return q;
        });
        return permitido[0];
    }

    /** Consulta sin registrar: true si la clave ya agoto su cupo dentro de la ventana. */
    public boolean agotado(String clave) {
        long desde = clock.millis() - ventana.toMillis();
        boolean[] agotado = {false};
        // computeIfPresent corre bajo el lock de la clave, igual que intentar(): sin lecturas a medias.
        intentos.computeIfPresent(clave, (k, q) -> {
            agotado[0] = q.stream().filter(t -> t > desde).count() >= max;
            return q;
        });
        return agotado[0];
    }

    /** Olvida los intentos de la clave (ej. tras un login exitoso). */
    public void limpiar(String clave) {
        intentos.remove(clave);
    }

    private void purgar(long desde) {
        for (String clave : intentos.keySet())
            intentos.computeIfPresent(clave,
                    (k, q) -> (q.isEmpty() || q.peekLast() <= desde) ? null : q);
    }
}
