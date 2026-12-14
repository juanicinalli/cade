package com.snap.cade.security;

import org.springframework.security.core.Authentication;
import org.springframework.security.core.GrantedAuthority;
import org.springframework.security.core.context.SecurityContextHolder;

/** Consultas sobre el usuario actual: quien es y que puede ver. */
public final class Permisos {

    private Permisos() { }

    /** Email del usuario autenticado, o "sistema" si no hay uno (tareas internas). */
    public static String usuarioActual() {
        Authentication a = SecurityContextHolder.getContext().getAuthentication();
        return (a == null || a.getName() == null) ? "sistema" : a.getName();
    }

    public static boolean tieneRol(String... roles) {
        Authentication a = SecurityContextHolder.getContext().getAuthentication();
        if (a == null) return false;
        for (GrantedAuthority g : a.getAuthorities())
            for (String r : roles)
                if (g.getAuthority().equals("ROLE_" + r)) return true;
        return false;
    }

    /** Costos y margenes: solo ADMIN y COSTOS. El comercial y la consulta ven el precio de venta. */
    public static boolean verCostos() {
        return tieneRol("ADMIN", "COSTOS");
    }
}
