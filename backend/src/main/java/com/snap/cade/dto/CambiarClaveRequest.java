package com.snap.cade.dto;

import jakarta.validation.constraints.NotBlank;

public record CambiarClaveRequest(@NotBlank String actual, @NotBlank String nueva) {
}
