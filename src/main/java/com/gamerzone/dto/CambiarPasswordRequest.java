package com.gamerzone.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public record CambiarPasswordRequest(

        @NotBlank(message = "Escribe tu contraseña actual")
        String actual,

        @NotBlank(message = "Escribe la nueva contraseña")
        @Size(min = 8, max = 60, message = "La nueva contraseña debe tener entre 8 y 60 caracteres")
        String nueva
) {
}