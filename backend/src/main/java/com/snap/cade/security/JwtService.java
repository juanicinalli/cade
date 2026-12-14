package com.snap.cade.security;

import io.jsonwebtoken.Claims;
import io.jsonwebtoken.Jwts;
import io.jsonwebtoken.security.Keys;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.security.core.GrantedAuthority;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.stereotype.Service;

import javax.crypto.SecretKey;
import java.nio.charset.StandardCharsets;
import java.time.ZoneId;
import java.util.Date;
import java.util.List;
import java.util.stream.Collectors;

/** Genera y valida los tokens JWT usados para autenticar las peticiones. */
@Service
public class JwtService {

    private final SecretKey key;
    private final long expirationMs;

    public JwtService(
            @Value("${security.jwt.secret}") String secret,
            @Value("${security.jwt.expiration-ms}") long expirationMs) {
        this.key = Keys.hmacShaKeyFor(secret.getBytes(StandardCharsets.UTF_8));
        this.expirationMs = expirationMs;
    }

    public String generarToken(UserDetails user) {
        return generarToken(user, new Date());
    }

    /** Variante con fecha de emision explicita (permite probar sesiones anteriores a un cambio de clave). */
    String generarToken(UserDetails user, Date ahora) {
        List<String> roles = user.getAuthorities().stream()
                .map(GrantedAuthority::getAuthority)
                .collect(Collectors.toList());
        return Jwts.builder()
                .subject(user.getUsername())
                .claim("roles", roles)
                .issuedAt(ahora)
                .expiration(new Date(ahora.getTime() + expirationMs))
                .signWith(key)
                .compact();
    }

    public String extraerEmail(String token) {
        return parse(token).getSubject();
    }

    public boolean esValido(String token, UserDetails user) {
        try {
            Claims c = parse(token);
            return c.getSubject().equals(user.getUsername())
                    && c.getExpiration().after(new Date())
                    && emitidoDespuesDelCambioDeClave(c, user);
        } catch (Exception e) {
            return false;
        }
    }

    /**
     * Cambiar o resetear la clave cierra las sesiones anteriores: un token emitido antes de
     * {@code claveActualizadaEn} no vale. Se compara en segundos (el "iat" del JWT no tiene
     * mas precision), de modo que el token fresco emitido tras el cambio siempre es valido.
     */
    private boolean emitidoDespuesDelCambioDeClave(Claims c, UserDetails user) {
        if (!(user instanceof UsuarioPrincipal p) || p.getClaveActualizadaEn() == null) return true;
        if (c.getIssuedAt() == null) return false;
        long cambio = p.getClaveActualizadaEn().atZone(ZoneId.systemDefault()).toEpochSecond();
        return c.getIssuedAt().toInstant().getEpochSecond() >= cambio;
    }

    private Claims parse(String token) {
        return Jwts.parser()
                .verifyWith(key)
                .build()
                .parseSignedClaims(token)
                .getPayload();
    }

    public long getExpirationMs() {
        return expirationMs;
    }
}
