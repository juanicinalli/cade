package com.snap.cade.service;

import com.snap.cade.domain.PasswordResetToken;
import com.snap.cade.domain.Usuario;
import com.snap.cade.repo.PasswordResetTokenRepository;
import com.snap.cade.repo.UsuarioRepository;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.transaction.support.TransactionSynchronization;
import org.springframework.transaction.support.TransactionSynchronizationManager;
import org.springframework.web.server.ResponseStatusException;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.security.SecureRandom;
import java.time.Clock;
import java.time.Duration;
import java.time.LocalDateTime;
import java.util.Base64;
import java.util.HexFormat;

/**
 * Recuperacion de clave por mail.
 * <ul>
 *   <li>Token: 32 bytes de SecureRandom en base64 url-safe. Solo se guarda su SHA-256.</li>
 *   <li>Vigencia 30 minutos, un solo uso; pedir uno nuevo invalida los anteriores.</li>
 *   <li>{@link #solicitar} nunca informa si el email existe (el controlador responde siempre igual).</li>
 * </ul>
 */
@Service
public class PasswordResetService {

    private static final Logger log = LoggerFactory.getLogger(PasswordResetService.class);
    static final Duration VIGENCIA = Duration.ofMinutes(30);
    private static final SecureRandom RANDOM = new SecureRandom();

    private final UsuarioRepository usuarios;
    private final PasswordResetTokenRepository tokens;
    private final PasswordResetMailer mailer;
    private final UsuarioService usuarioService;
    private final Clock clock;
    private final String baseUrl;
    private final RateLimiter porEmail;
    private final RateLimiter porIp;

    public PasswordResetService(UsuarioRepository usuarios,
                                PasswordResetTokenRepository tokens,
                                PasswordResetMailer mailer,
                                UsuarioService usuarioService,
                                Clock clock,
                                @Value("${app.base-url:http://localhost:8081}") String baseUrl,
                                @Value("${app.recuperacion.max-por-email:3}") int maxPorEmail,
                                @Value("${app.recuperacion.max-por-ip:10}") int maxPorIp,
                                @Value("${app.recuperacion.ventana-minutos:15}") int ventanaMinutos) {
        this.usuarios = usuarios;
        this.tokens = tokens;
        this.mailer = mailer;
        this.usuarioService = usuarioService;
        this.clock = clock;
        this.baseUrl = baseUrl.endsWith("/") ? baseUrl.substring(0, baseUrl.length() - 1) : baseUrl;
        Duration ventana = Duration.ofMinutes(ventanaMinutos);
        this.porEmail = new RateLimiter(maxPorEmail, ventana, clock);
        this.porIp = new RateLimiter(maxPorIp, ventana, clock);
    }

    public boolean recuperoPorMailHabilitado() {
        return mailer.habilitado();
    }

    /**
     * Procesa el pedido sin revelar nada: no lanza error ni cambia de comportamiento visible
     * segun el email exista, este inactivo, supere el limite o falte el SMTP.
     */
    @Transactional
    public void solicitar(String emailCrudo, String ip) {
        String email = emailCrudo == null ? "" : emailCrudo.trim().toLowerCase();

        // Ambos contadores se consumen siempre (sin cortocircuito) y cuentan emails inexistentes.
        boolean okEmail = porEmail.intentar("email:" + email);
        boolean okIp = porIp.intentar("ip:" + (ip == null ? "?" : ip));
        if (!okEmail || !okIp) {
            log.warn("Recuperacion de clave limitada por frecuencia (ip={})", ip);
            return;
        }
        if (!mailer.habilitado()) {
            log.warn("Se pidio recuperar una clave pero el correo no esta configurado (MAIL_HOST vacio): no se envia nada");
            return;
        }

        Usuario u = usuarios.findByEmail(email).filter(Usuario::isActivo).orElse(null);
        if (u == null) return;

        LocalDateTime ahora = LocalDateTime.now(clock);
        tokens.invalidarPendientes(u.getId(), ahora);

        String token = generarToken();
        PasswordResetToken t = new PasswordResetToken();
        t.setUsuarioId(u.getId());
        t.setTokenHash(sha256Hex(token));
        t.setExpiraEn(ahora.plus(VIGENCIA));
        tokens.save(t);

        String destino = u.getEmail(), nombre = u.getNombre();
        String link = baseUrl + "/restablecer?token=" + token;
        despuesDelCommit(() -> mailer.enviar(destino, nombre, link));
    }

    /**
     * Ejecuta la accion recien cuando la transaccion confirma. El envio es asincrono: si saliera
     * dentro de la transaccion, el mail podria llegar antes del commit (token todavia invisible)
     * o despues de un rollback (enlace a un token que nunca se guardo). Sin transaccion activa
     * se ejecuta de inmediato.
     */
    private static void despuesDelCommit(Runnable accion) {
        if (!TransactionSynchronizationManager.isSynchronizationActive()) {
            accion.run();
            return;
        }
        TransactionSynchronizationManager.registerSynchronization(new TransactionSynchronization() {
            @Override
            public void afterCommit() {
                accion.run();
            }
        });
    }

    /** Valida el token (existe, vigente, sin usar), lo consume y fija la clave nueva. */
    @Transactional
    public void restablecer(String token, String nueva) {
        PasswordPolicy.validar(nueva); // antes de tocar el token: una clave rechazada no lo gasta

        LocalDateTime ahora = LocalDateTime.now(clock);
        PasswordResetToken t = token == null ? null
                : tokens.findByTokenHash(sha256Hex(token)).orElse(null);
        if (t == null || t.getUsadoEn() != null || !t.getExpiraEn().isAfter(ahora))
            throw enlaceInvalido();

        Usuario u = usuarios.findById(t.getUsuarioId()).filter(Usuario::isActivo)
                .orElseThrow(PasswordResetService::enlaceInvalido);

        if (tokens.marcarUsado(t.getId(), ahora) != 1) throw enlaceInvalido();
        usuarioService.establecerClave(u, nueva);
    }

    private static ResponseStatusException enlaceInvalido() {
        return new ResponseStatusException(HttpStatus.BAD_REQUEST,
                "El enlace no es válido o ya venció. Pedí uno nuevo.");
    }

    private static String generarToken() {
        byte[] bytes = new byte[32];
        RANDOM.nextBytes(bytes);
        return Base64.getUrlEncoder().withoutPadding().encodeToString(bytes);
    }

    static String sha256Hex(String valor) {
        try {
            return HexFormat.of().formatHex(
                    MessageDigest.getInstance("SHA-256").digest(valor.getBytes(StandardCharsets.UTF_8)));
        } catch (NoSuchAlgorithmException e) {
            throw new IllegalStateException(e);
        }
    }
}
