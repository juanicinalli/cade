package com.snap.cade.dto;

import java.util.Set;

public record LoginResponse(
        String token,
        long expiraEnMs,
        String email,
        String nombre,
        Set<String> roles,
        boolean debeCambiarClave) {
}
