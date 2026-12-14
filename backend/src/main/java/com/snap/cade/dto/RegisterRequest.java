package com.snap.cade.dto;

import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

import java.util.Set;

public record RegisterRequest(
        @NotBlank @Email String email,
        @NotBlank @Size(min = 10, message = "La clave debe tener al menos 10 caracteres") String password,
        @NotBlank String nombre,
        Set<String> roles) {
}
