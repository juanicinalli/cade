package com.snap.cade.dto;

import com.snap.cade.domain.Rol;
import com.snap.cade.domain.Usuario;

import java.util.Set;
import java.util.stream.Collectors;

/** Vista publica de un usuario (nunca expone el hash de la clave). */
public record UsuarioDTO(
        Long id,
        String email,
        String nombre,
        boolean activo,
        Set<String> roles) {

    public static UsuarioDTO from(Usuario u) {
        return new UsuarioDTO(
                u.getId(),
                u.getEmail(),
                u.getNombre(),
                u.isActivo(),
                u.getRoles().stream().map(Rol::getNombre).collect(Collectors.toSet()));
    }
}
