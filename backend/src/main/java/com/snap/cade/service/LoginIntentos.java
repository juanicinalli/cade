package com.snap.cade.service;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Component;
import org.springframework.web.server.ResponseStatusException;

import java.time.Clock;
import java.time.Duration;

/**
 * Freno a la fuerza bruta del login. Cuenta solo los intentos FALLIDOS, con dos contadores:
 * por (email + IP) y por IP. Nunca se bloquea una cuenta por email a secas: eso permitiria que
 * un atacante deje afuera al administrador desde cualquier lado (mismo criterio que la
 * recuperacion de clave). Un login exitoso limpia el contador de (email + IP); el de IP no,
 * para que acertar una cuenta propia no libere a quien prueba muchas otras.
 * Estado en memoria: se pierde al reiniciar y no se comparte entre instancias.
 */
@Component
public class LoginIntentos {

    private static final Logger log = LoggerFactory.getLogger(LoginIntentos.class);

    static final String MENSAJE = "Demasiados intentos. Probá de nuevo en unos minutos.";

    private final RateLimiter porEmailIp;
    private final RateLimiter porIp;

    public LoginIntentos(@Value("${app.login.max-por-email-ip:5}") int maxPorEmailIp,
                         @Value("${app.login.max-por-ip:30}") int maxPorIp,
                         @Value("${app.login.ventana-minutos:15}") int ventanaMinutos,
                         Clock clock) {
        Duration ventana = Duration.ofMinutes(ventanaMinutos);
        this.porEmailIp = new RateLimiter(maxPorEmailIp, ventana, clock);
        this.porIp = new RateLimiter(maxPorIp, ventana, clock);
    }

    /** Lanza 429 si alguno de los contadores ya agoto su cupo. Se llama ANTES de autenticar. */
    public void verificarPermitido(String email, String ip) {
        if (porEmailIp.agotado(claveEmailIp(email, ip)) || porIp.agotado(claveIp(ip))) {
            log.warn("Login limitado por frecuencia (ip={})", ip);
            throw new ResponseStatusException(HttpStatus.TOO_MANY_REQUESTS, MENSAJE);
        }
    }

    public void registrarFallo(String email, String ip) {
        porEmailIp.intentar(claveEmailIp(email, ip));
        porIp.intentar(claveIp(ip));
    }

    public void registrarExito(String email, String ip) {
        porEmailIp.limpiar(claveEmailIp(email, ip));
    }

    private static String claveEmailIp(String email, String ip) {
        return normalizar(email) + "|" + normalizar(ip);
    }

    private static String claveIp(String ip) {
        return "ip:" + normalizar(ip);
    }

    private static String normalizar(String valor) {
        return valor == null ? "?" : valor.trim().toLowerCase();
    }
}
