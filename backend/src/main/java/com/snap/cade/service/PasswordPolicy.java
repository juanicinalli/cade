package com.snap.cade.service;

import org.springframework.http.HttpStatus;
import org.springframework.web.server.ResponseStatusException;

/** Reglas de clave para toda clave nueva (alta, reseteo y cambio). Las claves existentes no se tocan. */
public final class PasswordPolicy {

    public static final int MIN = 10;
    /** BCrypt solo usa los primeros 72 bytes: mas largo seria ignorado en silencio. */
    public static final int MAX_BYTES = 72;

    private PasswordPolicy() { }

    public static void validar(String clave) {
        if (clave == null || clave.length() < MIN)
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST,
                    "La clave debe tener al menos " + MIN + " caracteres");
        if (clave.getBytes(java.nio.charset.StandardCharsets.UTF_8).length > MAX_BYTES)
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST,
                    "La clave no puede superar los " + MAX_BYTES + " caracteres");
    }
}
