package com.snap.cade.dto;

import jakarta.validation.constraints.NotBlank;

/** La longitud minima de la clave la valida PasswordPolicy para devolver un mensaje claro. */
public record RestablecerRequest(@NotBlank String token, @NotBlank String password) {
}
