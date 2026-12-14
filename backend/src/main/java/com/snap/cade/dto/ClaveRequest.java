package com.snap.cade.dto;

import jakarta.validation.constraints.NotBlank;

/** Nueva clave definida por un ADMIN para otro usuario. */
public record ClaveRequest(@NotBlank String password) {
}
