package com.snap.cade.security;

import org.springframework.security.core.GrantedAuthority;
import org.springframework.security.core.userdetails.User;

import java.time.LocalDateTime;
import java.util.Collection;

/** User de Spring Security que ademas lleva la fecha del ultimo cambio de clave. */
public class UsuarioPrincipal extends User {

    private final LocalDateTime claveActualizadaEn;
    private final boolean debeCambiarClave;

    public UsuarioPrincipal(String username, String password,
                            Collection<? extends GrantedAuthority> authorities,
                            boolean enabled, LocalDateTime claveActualizadaEn) {
        this(username, password, authorities, enabled, claveActualizadaEn, false);
    }

    public UsuarioPrincipal(String username, String password,
                            Collection<? extends GrantedAuthority> authorities,
                            boolean enabled, LocalDateTime claveActualizadaEn, boolean debeCambiarClave) {
        super(username, password, enabled, true, true, true, authorities);
        this.claveActualizadaEn = claveActualizadaEn;
        this.debeCambiarClave = debeCambiarClave;
    }

    /** true si la clave es temporal: solo se permite cambiarla (ver ClaveObligatoriaFilter). */
    public boolean isDebeCambiarClave() {
        return debeCambiarClave;
    }

    /** null si la clave nunca se cambio desde el alta: no restringe ninguna sesion. */
    public LocalDateTime getClaveActualizadaEn() {
        return claveActualizadaEn;
    }
}
